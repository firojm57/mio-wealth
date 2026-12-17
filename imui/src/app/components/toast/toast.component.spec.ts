import { TestBed } from '@angular/core/testing';
import { ToastComponent } from './toast.component';
import { ToastService } from '../../services/toast.service';

describe('ToastComponent', () => {
  function render(type?: 'info' | 'danger') {
    const fixture = TestBed.createComponent(ToastComponent);
    if (type) TestBed.inject(ToastService).showToast('Saved', type);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('keeps a polite live region in the page before any message', () => {
    const region = render().querySelector('[role="status"]')!;
    expect(region.getAttribute('aria-live')).toBe('polite');
  });

  it('announces errors as alerts and other messages politely', () => {
    expect(render('danger').querySelector('[role="alert"]')?.textContent).toContain('Saved');
    TestBed.resetTestingModule();
    expect(render('info').querySelector('[role="alert"]')).toBeNull();
  });
});
