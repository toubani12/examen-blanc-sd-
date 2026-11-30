export type ProductState = 'DISPONIBLE' | 'RUPTURE' | 'PRODUCTION' | 'ABANDON';
export type OrderStatus = 'CREEE' | 'ACTIVEE' | 'ABANDONNEE' | 'EN_PREPARATION' | 'EXPEDIEE' | 'LIVREE';

export interface Customer { id: string; name: string; address: string; email: string; phone: string; }
export interface Category { id: string; name: string; description: string; productCount: number; }
export interface Product { id: string; name: string; price: number; quantity: number; state: ProductState; categoryId: string; categoryName: string; }
export interface OrderLine { id: string; productId: string; productName: string; quantity: number; unitPrice: number; discount: number; }
export interface Order { id: string; customerId: string; orderDate: string; deliveryDate: string; deliveryAddress: string; status: OrderStatus; total: number; lines: OrderLine[]; }
export interface StoredEvent { sequence: number; type: string; aggregateType: string; timestamp: string; payload: any; }
export interface WindowStats { count: number; total: number; windowStart: number; windowEnd: number; }
export interface Analytics { windowSeconds: number; current: WindowStats; lastClosed: WindowStats; history: WindowStats[]; serverTime: number; }

export const NEXT_STATUS: Record<OrderStatus, OrderStatus[]> = {
  CREEE: ['ACTIVEE', 'ABANDONNEE'],
  ACTIVEE: ['EN_PREPARATION', 'ABANDONNEE'],
  EN_PREPARATION: ['EXPEDIEE'],
  EXPEDIEE: ['LIVREE'],
  ABANDONNEE: [],
  LIVREE: [],
};

export const STATUS_LABEL: Record<OrderStatus, string> = {
  CREEE: 'Créée', ACTIVEE: 'Activée', ABANDONNEE: 'Abandonnée', EN_PREPARATION: 'En préparation', EXPEDIEE: 'Expédiée', LIVREE: 'Livrée',
};
export const STATE_LABEL: Record<ProductState, string> = {
  DISPONIBLE: 'Disponible', RUPTURE: 'Rupture', PRODUCTION: 'Production', ABANDON: 'Abandon',
};
