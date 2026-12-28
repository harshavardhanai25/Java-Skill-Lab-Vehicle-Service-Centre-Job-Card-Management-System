import { CanDeactivateFn } from '@angular/router';

// Components implementing this interface can warn users before leaving with unsaved form edits.
export interface HasUnsavedChanges {
  hasUnsavedChanges(): boolean;
}

export const unsavedChangesGuard: CanDeactivateFn<HasUnsavedChanges> = (component) => {
  if (component && typeof component.hasUnsavedChanges === 'function' && component.hasUnsavedChanges()) {
    return confirm('You have unsaved form changes. Leave this page anyway?');
  }
  return true;
};
