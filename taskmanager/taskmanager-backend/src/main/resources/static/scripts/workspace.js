'use strict';
const $ = id => document.getElementById(id);
let token = sessionStorage.getItem('taskflow_token') || '';
let username = sessionStorage.getItem('taskflow_username') || '';
let tasks = [], scope = 'all', registration = false, editing = null, busy = false, generation = 0;
localStorage.removeItem('jwt_token');
localStorage.removeItem('user_info');

function text(id, value) { $(id).textContent = value; }
function node(tag, className, value) {
  const element=document.createElement(tag);
  if(className) element.className=className;
  if(value!==undefined) element.textContent=value;
  return element;
}
async function request(path, method='GET', data) {
  const headers={};
  if(data!==undefined) headers['Content-Type']='application/json';
  if(token && !path.startsWith('/auth/')) headers.Authorization='Bearer '+token;
  const response=await fetch('/api'+path,{method,headers,body:data===undefined?undefined:JSON.stringify(data),cache:'no-store'});
  if(response.status===401 && !path.startsWith('/auth/')) { signOut('Session expired. Sign in again.'); throw Error('Session expired.'); }
  const result=response.status===204?null:await response.json().catch(()=>null);
  if(!response.ok) throw Error(result?.message || 'Request failed ('+response.status+').');
  return result;
}
function authMode(register) {
  registration=register;
  $('email-label').hidden=!register;
  $('email').required=register;
  $('password').minLength=register?12:0;
  $('password').autocomplete=register?'new-password':'current-password';
  text('auth-title',register?'Create your account':'Sign in');
  text('auth-copy',register?'Choose a username and a password of at least 12 characters.':'Continue to your task workspace.');
  text('auth-submit',register?'Create account':'Sign in');
  text('switch-auth',register?'Already have an account? Sign in':'Create an account');
  text('auth-error','');
}
function signOut(message='') {
  generation++;token='';username='';tasks=[];editing=null;busy=false;scope='all';sessionStorage.removeItem('taskflow_token');sessionStorage.removeItem('taskflow_username');
  if($('task-dialog').open) $('task-dialog').close();
  $('workspace').hidden=true;$('auth').hidden=false;$('auth-form').reset();authMode(false);text('auth-error',message);
}
async function loadTasks() {
  const current=++generation;
  text('board-status','Loading tasks…');text('board-error','');
  try {
    const result=await request('/tasks');
    if(current!==generation || !token) return;
    tasks=Array.isArray(result)?result:[];
    render();
    text('board-status','');
  } catch(err) {
    if(current===generation && token) {text('board-error',err.message);text('board-status','');}
  }
}
function enter() {
  $('auth').hidden=true;$('workspace').hidden=false;
  text('account-name',username);text('avatar',(username[0]||'U').toUpperCase());
  setScope('all');loadTasks();
}
function setScope(value) {
  scope=value;
  for(const [id,key] of [['all-tasks','all'],['my-tasks','mine'],['shared-tasks','shared']]) {
    $(id).classList.toggle('selected',key===value);
    $(id).setAttribute('aria-pressed',String(key===value));
  }
  render();
}
function render() {
  const counts=BoardUtils.summary(tasks);
  for(const k of Object.keys(counts)) text(k,counts[k]);
  const items=BoardUtils.filter(tasks,{query:$('search').value,priority:$('priority-filter').value,scope,username});
  const columns=$('columns');columns.replaceChildren();
  const labels={PENDING:'To do',IN_PROGRESS:'In progress',COMPLETED:'Completed'};
  for(const status of BoardUtils.STATUSES) {
    const group=items.filter(t=>t.status===status);
    const column=node('section','column');const head=node('div','column-header');
    head.append(node('h2','',labels[status]),node('span','count',String(group.length)));column.append(head);
    if(!group.length) column.append(node('p','empty','No tasks here.'));
    for(const task of group) {
      const card=node('article','task-card');
      card.append(node('h3','',task.title));
      if(task.description) card.append(node('p','',task.description));
      const tags=node('div','tag-row');
      const priority=['HIGH','MEDIUM','LOW'].includes(task.priority)?task.priority:'UNKNOWN';
      tags.append(node('span','tag '+priority.toLowerCase(),priority.toLowerCase()+' priority'));
      if(task.ownerUsername!==username) tags.append(node('span','tag','Shared'));
      card.append(tags);
      if(task.dueDate) card.append(node('div','task-meta'+(BoardUtils.isOverdue(task)?' late':''),'Due '+task.dueDate));
      card.append(node('div','task-meta','Owner: '+(task.ownerUsername||'Unknown')));
      if(task.collaborators?.length) card.append(node('div','task-meta','Shared with: '+task.collaborators.join(', ')));
      if(task.ownerUsername===username) {
        const edit=node('button','card-action','Edit task');edit.type='button';edit.addEventListener('click',()=>openTask(task));card.append(edit);
      }
      column.append(card);
    }
    columns.append(column);
  }
}
function openTask(task=null) {
  editing=task; $('task-form').reset();text('dialog-title',task?'Edit task':'New task');text('dialog-error','');
  $('task-title').value=task?.title||'';$('task-description').value=task?.description||'';
  $('task-priority').value=task?.priority||'MEDIUM';$('task-status').value=task?.status||'PENDING';$('task-date').value=task?.dueDate||'';
  $('delete-task').hidden=!task;$('share-section').hidden=!task;
  $('task-dialog').showModal();
}
async function mutate(action) {
  if(busy) return;
  const originalToken=token;
  busy=true;for(const id of ['save-task','share','delete-task','close-dialog']) $(id).disabled=true;
  text('dialog-error','');
  try { await action(); if(token===originalToken && token) { $('task-dialog').close(); await loadTasks(); } }
  catch(err){ if(token===originalToken) text('dialog-error',err.message); }
  finally { busy=false;for(const id of ['save-task','share','delete-task','close-dialog']) $(id).disabled=false; }
}
$('switch-auth').addEventListener('click',()=>authMode(!registration));
$('auth-form').addEventListener('submit',async e=>{
  e.preventDefault();const button=$('auth-submit');button.disabled=true;text('auth-error','');
  const user=$('username').value.trim(), password=$('password').value;
  try{
    if(registration){await request('/auth/register','POST',{username:user,email:$('email').value.trim(),password});authMode(false);$('password').value='';text('auth-copy','Account created. Sign in to continue.');return;}
    const res=await request('/auth/login','POST',{username:user,password});
    if(!res?.token) throw Error('No session returned.');
    token=res.token;username=user;sessionStorage.setItem('taskflow_token',token);sessionStorage.setItem('taskflow_username',username);$('password').value='';enter();
  }catch(err){text('auth-error',err.message);}
  finally{button.disabled=false;}
});
$('signout').addEventListener('click',()=>signOut());
$('new-task').addEventListener('click',()=>openTask());
$('refresh').addEventListener('click',loadTasks);
$('all-tasks').addEventListener('click',()=>setScope('all'));
$('my-tasks').addEventListener('click',()=>setScope('mine'));
$('shared-tasks').addEventListener('click',()=>setScope('shared'));
$('search').addEventListener('input',render);$('priority-filter').addEventListener('change',render);
$('close-dialog').addEventListener('click',()=>$('task-dialog').close());
$('task-dialog').addEventListener('cancel',e=>{if(busy)e.preventDefault();});
$('task-form').addEventListener('submit',e=>{
  e.preventDefault();
  const data={title:$('task-title').value.trim(),description:$('task-description').value,priority:$('task-priority').value,status:$('task-status').value,dueDate:$('task-date').value||null};
  if(!data.title){text('dialog-error','Enter a title.');return;}
  mutate(()=>request(editing?'/tasks/'+editing.id:'/tasks',editing?'PUT':'POST',data));
});
$('share').addEventListener('click',()=>{
  const name=$('collaborator').value.trim();
  if(!editing||!name){text('dialog-error','Enter a collaborator username.');return;}
  mutate(()=>request('/tasks/'+editing.id+'/collaborators/'+encodeURIComponent(name),'PUT'));
});
$('delete-task').addEventListener('click',()=>{
  if(editing && confirm('Delete this task permanently?'))mutate(()=>request('/tasks/'+editing.id,'DELETE'));
});
if(token && username) enter(); else authMode(false);
