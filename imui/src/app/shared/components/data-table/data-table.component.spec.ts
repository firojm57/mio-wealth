import { TestBed } from '@angular/core/testing';
import { DataTableComponent } from './data-table.component';

describe('DataTableComponent', () => {
  function render(row: object, rowLabelKey?: string) {
    const fixture = TestBed.createComponent(DataTableComponent);
    fixture.componentRef.setInput('columns', [{ key: 'name', label: 'Name' }]);
    fixture.componentRef.setInput('data', [row]);
    fixture.componentRef.setInput('actions', [{ id: 'delete', icon: 'icon-trash', title: 'Delete saving', variant: 'icon' }]);
    if (rowLabelKey) fixture.componentRef.setInput('rowLabelKey', rowLabelKey);
    fixture.detectChanges();
    return fixture.nativeElement.querySelector('tbody button') as HTMLButtonElement;
  }

  it('names icon buttons after the row they act on', () => {
    expect(render({ id: 1, name: 'PPF' }).getAttribute('aria-label')).toBe('Delete saving: PPF');
    TestBed.resetTestingModule();
    expect(render({ id: 2, title: 'Rent' }, 'title').getAttribute('aria-label')).toBe('Delete saving: Rent');
  });
});
