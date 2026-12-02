import {Directive, ElementRef, OnDestroy, OnInit, inject} from '@angular/core';

/** Subtle scroll reveal: adds .reveal, then .revealed once the element enters the viewport (CSS handles reduced motion). */
@Directive({
  selector: '[appReveal]',
  standalone: true,
  host: {class: 'reveal'},
})
export class RevealDirective implements OnInit, OnDestroy {
  private el = inject(ElementRef<HTMLElement>);
  private observer?: IntersectionObserver;

  ngOnInit(): void {
    if (typeof IntersectionObserver === 'undefined') {
      this.el.nativeElement.classList.add('revealed');
      return;
    }
    this.observer = new IntersectionObserver(entries => {
      if (entries.some(e => e.isIntersecting)) {
        this.el.nativeElement.classList.add('revealed');
        this.observer?.disconnect();
      }
    }, {rootMargin: '0px 0px -10% 0px'});
    this.observer.observe(this.el.nativeElement);
  }

  ngOnDestroy(): void {
    this.observer?.disconnect();
  }
}
