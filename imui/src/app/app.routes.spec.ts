import { routes } from './app.routes';

describe('Routes', () => {
  it('give every page its own browser title', () => {
    const pages = routes.filter(r => r.loadComponent);
    const titles = pages.map(r => r.title as string);
    expect(titles.every(t => / · Mio Wealth$/.test(t))).toBe(true);
    expect(new Set(titles).size).toBe(pages.length);
  });
});
