import { TestBed, ComponentFixture } from '@angular/core/testing';
import { ContentComponent } from './content.component';
import { TranslateModule } from '@ngx-translate/core';

describe('ContentComponent', () => {
  let component: ContentComponent;
  let fixture: ComponentFixture<ContentComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ContentComponent, TranslateModule.forRoot()]
    }).compileComponents();

    fixture = TestBed.createComponent(ContentComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create the Content component', () => {
    expect(component).toBeTruthy();
  });
});
