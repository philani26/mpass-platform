import {Component, inject} from '@angular/core';
import {toSignal} from '@angular/core/rxjs-interop';
import {ActivatedRoute} from '@angular/router';
import {map} from 'rxjs';

import {ResourceConfig} from '../shared/resource';
import {ResourceFormComponent} from '../shared/resource-form.component';
import {ResourceListComponent} from '../shared/resource-list.component';

/** Route page for a generic list; the route's data.config picks the module. */
@Component({
  selector: 'app-resource-list-page',
  standalone: true,
  imports: [ResourceListComponent],
  template: `<app-resource-list [config]="config()"></app-resource-list>`,
})
export class ResourceListPage {
  private route = inject(ActivatedRoute);
  config = toSignal(this.route.data.pipe(map(d => d['config'] as ResourceConfig)), {requireSync: true});
}

/** Route page for a generic form at {detailRoute}/:id ("new" creates). */
@Component({
  selector: 'app-resource-form-page',
  standalone: true,
  imports: [ResourceFormComponent],
  template: `<div style="max-width: 980px"><app-resource-form [config]="config()" [id]="id()"></app-resource-form></div>`,
})
export class ResourceFormPage {
  private route = inject(ActivatedRoute);
  config = toSignal(this.route.data.pipe(map(d => d['config'] as ResourceConfig)), {requireSync: true});
  id = toSignal(this.route.paramMap.pipe(map(p => p.get('id') || 'new')), {requireSync: true});
}
