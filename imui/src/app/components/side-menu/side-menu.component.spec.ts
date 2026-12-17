import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { Component } from '@angular/core';
import { TranslateModule } from '@ngx-translate/core';
import { SideMenuComponent } from './side-menu.component';
import { DashboardService } from '../../services/dashboard.service';

@Component({ template: '' })
class BlankComponent {}

describe('SideMenuComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SideMenuComponent, TranslateModule.forRoot()],
      providers: [
        provideRouter([
          { path: 'cash-flow', component: BlankComponent },
          { path: 'investments', component: BlankComponent }
        ])
      ]
    }).compileComponents();
  });

  async function renderAt(url: string) {
    await TestBed.inject(Router).navigateByUrl(url);
    const fixture = TestBed.createComponent(SideMenuComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('renders navigation entries as links', async () => {
    const el = await renderAt('/cash-flow');
    const hrefs = Array.from(el.querySelectorAll('aside a')).map((a) => a.getAttribute('href'));
    expect(hrefs).toContain('/investments');
  });

  it('marks only the current page with aria-current in each menu', async () => {
    const el = await renderAt('/cash-flow');
    const current = Array.from(el.querySelectorAll('a[aria-current="page"]')).map((a) => a.getAttribute('href'));
    expect(current).toEqual(['/cash-flow', '/cash-flow']);
  });

  it('closes the phone drawer when a link is chosen', async () => {
    const el = await renderAt('/cash-flow');
    const dashboard = TestBed.inject(DashboardService);
    dashboard.toggleMobileMenu();
    const drawerLinks = el.querySelectorAll('div.md\\:hidden aside a');
    (drawerLinks[1] as HTMLAnchorElement).click();
    expect(dashboard.mobileMenuOpen()).toBe(false);
  });

  it('shows the no-advice note and the legal links in both menus', async () => {
    const el = await renderAt('/cash-flow');
    for (const menu of Array.from(el.querySelectorAll('aside'))) {
      expect(menu.textContent).toContain('Mio Wealth does not give investment advice.');
      const hrefs = Array.from(menu.querySelectorAll('a')).map((a) => a.getAttribute('href'));
      expect(hrefs).toEqual(expect.arrayContaining(['/privacy', '/terms']));
    }
  });
});
