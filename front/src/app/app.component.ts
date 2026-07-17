import { Component, OnDestroy, OnInit } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent implements OnInit, OnDestroy {
  title = 'ecole';
  private routerEventsSub?: Subscription;
  private readonly onModalHidden = () => this.releaseScrollLockIfSafe();

  constructor(private router: Router) {}

  ngOnInit(): void {
    this.routerEventsSub = this.router.events.subscribe((event) => {
      if (event instanceof NavigationEnd) {
        this.cleanupAfterNavigation();
      }
    });

    if (typeof document !== 'undefined') {
      document.addEventListener('hidden.bs.modal', this.onModalHidden as EventListener, true);
      this.cleanupAfterNavigation();
    }
  }

  ngOnDestroy(): void {
    this.routerEventsSub?.unsubscribe();
    if (typeof document !== 'undefined') {
      document.removeEventListener('hidden.bs.modal', this.onModalHidden as EventListener, true);
    }
  }

  private cleanupAfterNavigation(): void {
    if (typeof document === 'undefined') {
      return;
    }

    const openModals = document.querySelectorAll('.modal.show');
    if (openModals.length > 0) {
      openModals.forEach((modal) => {
        modal.classList.remove('show');
        (modal as HTMLElement).style.display = 'none';
        modal.setAttribute('aria-hidden', 'true');
      });
    }

    this.releaseScrollLock();
  }

  private releaseScrollLockIfSafe(): void {
    if (typeof document === 'undefined') {
      return;
    }

    if (document.querySelector('.modal.show')) {
      return;
    }

    this.releaseScrollLock();
  }

  private releaseScrollLock(): void {
    if (typeof document === 'undefined') {
      return;
    }

    document.body.classList.remove('modal-open');
    document.body.style.removeProperty('overflow');
    document.body.style.removeProperty('padding-right');
    document.body.style.removeProperty('paddingRight');
    document.documentElement.style.removeProperty('overflow');
    document.querySelectorAll('.modal-backdrop').forEach((el) => el.remove());
  }
}
