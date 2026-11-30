import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe, JsonPipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { EcomApi } from './core/api';
import { auth } from './core/auth';
import {
  Analytics, Category, Customer, NEXT_STATUS, Order, OrderStatus, Product, ProductState,
  STATE_LABEL, STATUS_LABEL, StoredEvent,
} from './core/models';

type Tab = 'dashboard' | 'clients' | 'catalogue' | 'commandes' | 'analytics';

@Component({
  selector: 'app-root',
  imports: [FormsModule, DecimalPipe, DatePipe, JsonPipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnDestroy {
  private api = inject(EcomApi);
  auth = auth;
  STATUS_LABEL = STATUS_LABEL;
  STATE_LABEL = STATE_LABEL;
  NEXT_STATUS = NEXT_STATUS;
  states: ProductState[] = ['DISPONIBLE', 'RUPTURE', 'PRODUCTION', 'ABANDON'];

  tab = signal<Tab>('dashboard');
  customers = signal<Customer[]>([]);
  categories = signal<Category[]>([]);
  products = signal<Product[]>([]);
  orders = signal<Order[]>([]);
  message = signal<{ ok: boolean; text: string } | null>(null);
  events = signal<{ title: string; list: StoredEvent[] } | null>(null);
  analytics = signal<Analytics | null>(null);
  liveConnected = signal(false);
  private source?: EventSource;

  revenue = computed(() => this.orders().filter(o => o.status !== 'ABANDONNEE').reduce((s, o) => s + o.total, 0));
  available = computed(() => this.products().filter(p => p.state === 'DISPONIBLE'));
  customerName = (id: string) => this.customers().find(c => c.id === id)?.name ?? id;
  maxCount = computed(() => Math.max(1, ...(this.analytics()?.history ?? []).map(w => w.count)));
  maxTotal = computed(() => Math.max(1, ...(this.analytics()?.history ?? []).map(w => w.total)));

  // formulaires
  newCustomer = { name: '', address: '', email: '', phone: '' };
  newCategory = { name: '', description: '' };
  newProduct = { name: '', price: 100, quantity: 10, categoryId: '' };
  newOrder = { customerId: '', deliveryDate: this.inDays(5), deliveryAddress: '', lines: [{ productId: '', quantity: 1, discount: 0 }] };

  constructor() {
    this.refresh();
    this.connectAnalytics();
  }

  ngOnDestroy() { this.source?.close(); }

  show(t: Tab) { this.tab.set(t); this.refresh(); }

  refresh() {
    this.api.customers().subscribe({ next: v => this.customers.set(v), error: e => this.fail(e) });
    this.api.categories().subscribe({ next: v => this.categories.set(v), error: e => this.fail(e) });
    this.api.products().subscribe({ next: v => this.products.set(v), error: e => this.fail(e) });
    this.api.orders().subscribe({ next: v => this.orders.set(v), error: e => this.fail(e) });
  }

  /** Flux SSE de analytics-service (Kafka Streams, fenêtres de 5 s). */
  connectAnalytics() {
    this.source = new EventSource('/api/analytics/stream');
    this.source.onopen = () => this.liveConnected.set(true);
    this.source.onerror = () => this.liveConnected.set(false);
    this.source.onmessage = (m) => this.analytics.set(JSON.parse(m.data));
  }

  // ---------------------------------------------------------------- clients
  createCustomer() {
    this.api.createCustomer(this.newCustomer).subscribe({
      next: r => { this.ok(`Client ${r.id} créé (CustomerCreatedEvent)`); this.newCustomer = { name: '', address: '', email: '', phone: '' }; this.later(); },
      error: e => this.fail(e),
    });
  }

  // -------------------------------------------------------------- catalogue
  createCategory() {
    this.api.createCategory(this.newCategory.name, this.newCategory.description).subscribe({
      next: r => { this.ok(`Catégorie ${r.id} créée`); this.newCategory = { name: '', description: '' }; this.later(); },
      error: e => this.fail(e),
    });
  }

  createProduct() {
    this.api.createProduct(this.newProduct).subscribe({
      next: r => { this.ok(`Produit ${r.id} créé`); this.newProduct = { name: '', price: 100, quantity: 10, categoryId: '' }; this.later(); },
      error: e => this.fail(e),
    });
  }

  restock(p: Product, qty: string) {
    this.api.updateStock(p.id, +qty).subscribe({ next: () => { this.ok(`Stock de ${p.name} mis à ${qty}`); this.later(); }, error: e => this.fail(e) });
  }

  setState(p: Product, s: ProductState) {
    this.api.changeState(p.id, s).subscribe({ next: () => { this.ok(`${p.name} → ${STATE_LABEL[s]}`); this.later(); }, error: e => this.fail(e) });
  }

  // -------------------------------------------------------------- commandes
  addLine() { this.newOrder.lines.push({ productId: '', quantity: 1, discount: 0 }); }
  removeLine(i: number) { this.newOrder.lines.splice(i, 1); }

  draftTotal() {
    return this.newOrder.lines.reduce((s, l) => {
      const p = this.products().find(x => x.id === l.productId);
      return s + (p ? p.price * l.quantity * (1 - l.discount / 100) : 0);
    }, 0);
  }

  createOrder() {
    this.api.createOrder(this.newOrder).subscribe({
      next: r => {
        this.ok(`Commande ${r.id} créée`);
        this.newOrder = { customerId: '', deliveryDate: this.inDays(5), deliveryAddress: '', lines: [{ productId: '', quantity: 1, discount: 0 }] };
        this.later();
      },
      error: e => this.fail(e),
    });
  }

  move(o: Order, s: OrderStatus) {
    this.api.changeStatus(o.id, s).subscribe({ next: () => { this.ok(`Commande ${o.id} : ${STATUS_LABEL[o.status]} → ${STATUS_LABEL[s]}`); this.later(); }, error: e => this.fail(e) });
  }

  // ------------------------------------------------------------ event store
  showEvents(kind: 'customers' | 'products' | 'orders', id: string, title: string) {
    this.api.events(kind, id).subscribe({ next: list => this.events.set({ title, list }), error: e => this.fail(e) });
  }

  // ---------------------------------------------------------------- helpers
  barHeight(v: number, max: number) { return Math.max(2, Math.round((v / max) * 140)); }

  /** la projection (partie Query) est mise à jour de façon asynchrone : on relit après un court délai */
  private later() { setTimeout(() => this.refresh(), 700); }
  private inDays(n: number) { const d = new Date(); d.setDate(d.getDate() + n); return d.toISOString().substring(0, 10); }
  private ok(text: string) { this.message.set({ ok: true, text }); }
  private fail(e: HttpErrorResponse) {
    const text = e.error?.error ?? e.error?.message ?? (e.status === 403 ? 'Accès refusé : rôle ADMIN requis' : e.message);
    this.message.set({ ok: false, text });
  }
}
