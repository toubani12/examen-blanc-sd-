import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Category, Customer, Order, OrderStatus, Product, ProductState, StoredEvent } from './models';

/** Tous les appels passent par la gateway (/api -> gateway-service:8080). Commandes et requêtes sont séparées (CQRS). */
@Injectable({ providedIn: 'root' })
export class EcomApi {
  private http = inject(HttpClient);

  // ---- Customer-Service
  customers(): Observable<Customer[]> { return this.http.get<Customer[]>('/api/customers/queries'); }
  createCustomer(c: Partial<Customer>) { return this.http.post<{ id: string }>('/api/customers/commands', c); }
  updateCustomer(id: string, c: Partial<Customer>) { return this.http.put('/api/customers/commands/' + id, c); }

  // ---- Inventory-Service
  categories(): Observable<Category[]> { return this.http.get<Category[]>('/api/categories/queries'); }
  products(): Observable<Product[]> { return this.http.get<Product[]>('/api/products/queries'); }
  createCategory(name: string, description: string) { return this.http.post<{ id: string }>('/api/categories/commands', { name, description }); }
  createProduct(p: any) { return this.http.post<{ id: string }>('/api/products/commands', p); }
  updateStock(id: string, quantity: number) { return this.http.put('/api/products/commands/' + id + '/stock', { quantity }); }
  changeState(id: string, state: ProductState) { return this.http.put('/api/products/commands/' + id + '/state', { state }); }

  // ---- Order-Service
  orders(): Observable<Order[]> { return this.http.get<Order[]>('/api/orders/queries'); }
  createOrder(o: any) { return this.http.post<{ id: string }>('/api/orders/commands', o); }
  changeStatus(id: string, status: OrderStatus) { return this.http.put('/api/orders/commands/' + id + '/status', { status }); }

  // ---- Event Store (Axon Server)
  events(kind: 'customers' | 'products' | 'orders', id: string): Observable<StoredEvent[]> {
    return this.http.get<StoredEvent[]>(`/api/${kind}/commands/${id}/events`);
  }
}
