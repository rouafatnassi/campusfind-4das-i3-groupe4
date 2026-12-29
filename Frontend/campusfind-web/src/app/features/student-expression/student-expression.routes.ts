import { Routes } from '@angular/router';

/** Routes du service d'expression étudiante (MS4). */
export default [
  {
    path: '',
    title: 'Expression étudiante · CampusFind',
    loadComponent: () => import('./student-expression.page').then(m => m.StudentExpressionPage)
  }
] satisfies Routes;
