import { Directive, TemplateRef, ViewContainerRef, effect, inject, input } from '@angular/core';
import { AuthService } from '../../core/auth/auth.service';
import { RoleSistema } from '../../core/models/api.models';

@Directive({
  selector: '[appHasRole]',
  standalone: true,
})
export class HasRoleDirective {
  private readonly authService = inject(AuthService);
  private readonly templateRef = inject(TemplateRef<unknown>);
  private readonly viewContainer = inject(ViewContainerRef);

  readonly appHasRole = input.required<RoleSistema | readonly RoleSistema[]>();

  private visivel = false;

  constructor() {
    effect(() => {
      const esperado = this.appHasRole();
      const rolesPermitidas = Array.isArray(esperado) ? esperado : [esperado];
      const permitido = this.authService.possuiAlgumaRole(rolesPermitidas);

      if (permitido && !this.visivel) {
        this.viewContainer.createEmbeddedView(this.templateRef);
        this.visivel = true;
      } else if (!permitido && this.visivel) {
        this.viewContainer.clear();
        this.visivel = false;
      }
    });
  }
}
