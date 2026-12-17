import { NavigationError } from '@angular/router';
import angularJson from '../../angular.json';
import { reloadOnStalePage } from './app.config';

describe('reloadOnStalePage', () => {
  const staleError = (url: string) =>
    new NavigationError(1, url, new TypeError(`Failed to fetch dynamically imported module: http://x/chunk-OLD.js`));

  beforeEach(() => sessionStorage.clear());

  it('reloads a missing page file once per URL', () => {
    const open = vi.fn();
    reloadOnStalePage(staleError('/investments'), open);
    reloadOnStalePage(staleError('/investments'), open);
    expect(open).toHaveBeenCalledTimes(1);
    expect(open).toHaveBeenCalledWith('/investments');
  });

  it('leaves other navigation errors alone', () => {
    const open = vi.fn();
    reloadOnStalePage(new NavigationError(1, '/debt', new Error('guard failed')), open);
    expect(open).not.toHaveBeenCalled();
  });
});

describe('production build', () => {
  it('keeps content hashes in every file name, so a release never serves a stale cached file', () => {
    expect(angularJson.projects.imui.architect.build.configurations.production.outputHashing).toBe('all');
  });
});
