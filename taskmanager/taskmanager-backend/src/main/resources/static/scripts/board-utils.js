(function(root){
  'use strict';
  const STATUSES = ['PENDING','IN_PROGRESS','COMPLETED'];
  const localDay = (date = new Date()) => [date.getFullYear(), String(date.getMonth()+1).padStart(2,'0'), String(date.getDate()).padStart(2,'0')].join('-');
  const isOverdue = (task, today=localDay()) => Boolean(task.dueDate && task.dueDate < today && task.status !== 'COMPLETED');
  const summary = (tasks, today=localDay()) => ({
    total: tasks.length, active: tasks.filter(t=>t.status==='IN_PROGRESS').length,
    complete: tasks.filter(t=>t.status==='COMPLETED').length, overdue: tasks.filter(t=>isOverdue(t,today)).length
  });
  const filter = (tasks, {query='',priority='',scope='all',username='' }={}) => {
    const term=query.trim().toLowerCase();
    return tasks.filter(t => (!term || [t.title,t.description,t.ownerUsername].some(v=>String(v??'').toLowerCase().includes(term))) &&
      (!priority || priority===t.priority) && (scope==='all' || (scope==='mine'?t.ownerUsername===username:t.ownerUsername!==username)));
  };
  const api={STATUSES,localDay,isOverdue,summary,filter};
  if(typeof module !== 'undefined' && module.exports) module.exports=api; else root.BoardUtils=api;
})(typeof globalThis!=='undefined'?globalThis:this);
