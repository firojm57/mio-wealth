import { TestBed, ComponentFixture } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TranslateModule } from '@ngx-translate/core';
import { TopMenuComponent } from './top-menu.component';
import { DashboardService } from '../../services/dashboard.service';
import { AuthService } from '../../services/auth.service';
import { UserProfile } from '../../models/user.model';
import { routes } from '../../app.routes';

describe('TopMenuComponent', () => {
  let component: TopMenuComponent;
  let fixture: ComponentFixture<TopMenuComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TopMenuComponent, TranslateModule.forRoot()],
      providers: [
        DashboardService,
        provideRouter(routes),
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(TopMenuComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the TopMenu component', () => {
    expect(component).toBeTruthy();
  });

  it('should toggle profile dropdown state', () => {
    expect(component.showProfileDropdown).toBe(false);
    component.toggleProfileDropdown();
    expect(component.showProfileDropdown).toBe(true);
    component.closeDropdown();
    expect(component.showProfileDropdown).toBe(false);
  });

  it('shows the signed-in e-mail and no bell or Settings item', () => {
    TestBed.inject(AuthService).currentUser.set({ firstName: 'Asha', lastName: 'Rao', email: 'asha@example.com' } as UserProfile);
    component.toggleProfileDropdown();
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.textContent).toContain('asha@example.com');
    expect(el.querySelector('use[href$="icon-bell"]')).toBeNull();
    expect(el.textContent).not.toContain('NAV.SETTINGS');
  });

  it('shows no e-mail when the profile has none', () => {
    TestBed.inject(AuthService).currentUser.set({ firstName: 'Asha' } as UserProfile);
    component.toggleProfileDropdown();
    fixture.detectChanges();
    expect((fixture.nativeElement as HTMLElement).textContent).not.toContain('@');
  });
});
