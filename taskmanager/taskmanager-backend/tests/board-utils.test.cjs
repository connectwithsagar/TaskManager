const {test}=require('node:test');
const assert=require('node:assert/strict');
const {summary,filter,isOverdue,localDay}=require('../src/main/resources/static/scripts/board-utils.js');
const tasks=[
 {id:1,title:'Prepare report',description:'Monthly summary',priority:'HIGH',status:'PENDING',ownerUsername:'alice',dueDate:'2026-01-01'},
 {id:2,title:'Review design',description:'UI',priority:'MEDIUM',status:'IN_PROGRESS',ownerUsername:'bob',dueDate:'2026-02-01'},
 {id:3,title:'Finish course',priority:'LOW',status:'COMPLETED',ownerUsername:'alice',dueDate:'2026-01-01'}
];
test('summary includes overdue incomplete tasks only',()=>assert.deepEqual(summary(tasks,'2026-01-15'),{total:3,active:1,complete:1,overdue:1}));
test('same-day tasks and undated tasks are not overdue',()=>{assert.equal(isOverdue({status:'PENDING',dueDate:'2026-01-15'},'2026-01-15'),false);assert.equal(isOverdue({status:'PENDING'},'2026-01-15'),false);});
test('search is case-insensitive and searches descriptions',()=>assert.deepEqual(filter(tasks,{query:' MONTHLY '}).map(t=>t.id),[1]));
test('owner and shared filters distinguish accounts',()=>{assert.deepEqual(filter(tasks,{scope:'mine',username:'alice'}).map(t=>t.id),[1,3]);assert.deepEqual(filter(tasks,{scope:'shared',username:'alice'}).map(t=>t.id),[2]);});
test('priority and search compose',()=>assert.deepEqual(filter(tasks,{query:'report',priority:'LOW'}),[]));
test('local date is formatted without UTC conversion',()=>assert.equal(localDay(new Date(2026,0,5,23,30)),'2026-01-05'));
