import { Component } from '@angular/core';

@Component({
  selector: 'app-no-access',
  template: `<h1>Aucun espace disponible</h1><p>Votre compte n'a ni le rôle client ni le rôle conseiller.</p>`,
})
export class NoAccess {}
