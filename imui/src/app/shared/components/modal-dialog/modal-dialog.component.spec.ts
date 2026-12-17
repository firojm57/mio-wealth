import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ModalDialogComponent } from './modal-dialog.component';

@Component({
  imports: [ModalDialogComponent],
  template: `
    <button id="opener" (click)="open.set(true)">Add</button>
    <app-modal-dialog [isOpen]="open()" title="Add saving" (close)="open.set(false); closed = closed + 1">
      <div modal-body><input id="name" /></div>
      <div modal-footer><button id="save">Save</button></div>
    </app-modal-dialog>`
})
class HostComponent {
  readonly open = signal(false);
  closed = 0;
}

describe('ModalDialogComponent', () => {
  function openDialog() {
    const fixture = TestBed.createComponent(HostComponent);
    document.body.appendChild(fixture.nativeElement);
    fixture.detectChanges();
    const opener = fixture.nativeElement.querySelector('#opener') as HTMLButtonElement;
    opener.focus();
    opener.click();
    fixture.detectChanges();
    return { fixture, el: fixture.nativeElement as HTMLElement, opener };
  }

  const key = (k: string, shiftKey = false) => document.dispatchEvent(new KeyboardEvent('keydown', { key: k, shiftKey }));

  it('is a named modal dialog that focuses its first field', () => {
    const { el } = openDialog();
    const dialog = el.querySelector('[role="dialog"]')!;
    expect(dialog.getAttribute('aria-modal')).toBe('true');
    expect(el.querySelector('#' + dialog.getAttribute('aria-labelledby'))?.textContent).toBe('Add saving');
    expect(document.activeElement?.id).toBe('name');
  });

  it('closes once on Escape and gives focus back to the button that opened it', () => {
    const { fixture, el, opener } = openDialog();
    key('Escape');
    fixture.detectChanges();
    expect(el.querySelector('[role="dialog"]')).toBeNull();
    expect(fixture.componentInstance.closed).toBe(1);
    expect(document.activeElement).toBe(opener);
  });

  it('keeps Tab inside the dialog', () => {
    const { el } = openDialog();
    const close = el.querySelector('[aria-label="Close"]') as HTMLElement;
    (el.querySelector('#save') as HTMLElement).focus();
    key('Tab');
    expect(document.activeElement).toBe(close);
    key('Tab', true);
    expect(document.activeElement?.id).toBe('save');
  });
});
