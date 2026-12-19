import {
  ApplicationRef,
  ComponentRef,
  EnvironmentInjector,
  Injectable,
  Type,
  createComponent,
  inject,
} from '@angular/core';

@Injectable({ providedIn: 'root' })
export class BlockViewService {
  private readonly applicationRef = inject(ApplicationRef);
  private readonly environmentInjector = inject(EnvironmentInjector);

  create<T>(component: Type<T>): ComponentRef<T> {
    const { environmentInjector } = this;
    const created = createComponent(component, { environmentInjector });
    this.applicationRef.attachView(created.hostView);
    return created;
  }
}
