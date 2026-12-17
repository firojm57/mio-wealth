import { ApplicationConfig, LOCALE_ID, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { registerLocaleData } from '@angular/common';
import localeEnIn from '@angular/common/locales/en-IN';
import { NavigationEnd, NavigationError, Router, provideRouter, withComponentInputBinding, withNavigationErrorHandler } from '@angular/router';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideTranslateService } from '@ngx-translate/core';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { routes } from './app.routes';
import { errorInterceptor } from './interceptors/error.interceptor';
import { AuthService } from './services/auth.service';

registerLocaleData(localeEnIn);

const RELOADED_FOR = 'reloadedForStalePage';

/** A tab left open across a release may ask for a page file the new release no longer has: load that URL afresh, once. */
export function reloadOnStalePage(error: NavigationError, open = (url: string) => location.assign(url)): void {
  const message = String(error.error?.message ?? error.error);
  if (!/dynamically imported module|Importing a module script failed/i.test(message)) return;
  if (sessionStorage.getItem(RELOADED_FOR) === error.url) return;
  sessionStorage.setItem(RELOADED_FOR, error.url);
  open(error.url);
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    { provide: LOCALE_ID, useValue: 'en-IN' },
    provideRouter(routes, withComponentInputBinding(), withNavigationErrorHandler(e => reloadOnStalePage(e))),
    provideAppInitializer(() => {
      inject(Router).events.subscribe(e => e instanceof NavigationEnd && sessionStorage.removeItem(RELOADED_FOR));
    }),
    provideAppInitializer(() => inject(AuthService).restoreSession()),
    provideHttpClient(withInterceptors([errorInterceptor])),
    provideTranslateService({ fallbackLang: 'en', lang: 'en' }),
    provideTranslateHttpLoader({
      prefix: './assets/i18n/',
      suffix: '.json'
    })
  ]
};
