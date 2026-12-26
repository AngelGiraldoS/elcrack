export type Category = 'ELECTRONICS' | 'HOME' | 'SPORTS' | 'BOOKS' | 'SOFTWARE';
export type ProductType = 'PHYSICAL' | 'DIGITAL';
export type ProductSort = 'NEWEST' | 'PRICE_ASC' | 'PRICE_DESC' | 'NAME';

export interface Product {
  id: string;
  type: ProductType;
  name: string;
  description: string;
  category: Category;
  price: number;
  stock: number | null;
  weightGrams: number | null;
  downloadSizeMb: number | null;
  /** Cambia con cada modificación, incluidas las ventas. */
  version: number;
}

export type ProductInput = Omit<Product, 'id' | 'version'> & { version?: number };

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface ProductSearch {
  name?: string;
  category?: string;
  minPrice?: string;
  maxPrice?: string;
  sort?: string;
  page?: number;
}

export interface User {
  id: string;
  email: string;
  fullName: string;
  role: 'CUSTOMER' | 'ADMIN';
}

export interface Session {
  accessToken: string;
  expiresInSeconds: number;
  user: User;
}

/** Primer paso del ingreso cuando la cuenta tiene segundo factor. */
export interface MfaChallenge {
  mfaToken: string;
}

export interface MfaStatus {
  enabled: boolean;
  recoveryCodesLeft: number;
}

export interface MfaEnrollment {
  secret: string;
  uri: string;
}

export interface Address {
  recipient: string;
  street: string;
  city: string;
  postalCode: string;
  country: string;
}

export interface Order {
  id: string;
  createdAt: string;
  total: number;
  items: { productId: string; productName: string; unitPrice: number; quantity: number; subtotal: number }[];
  shippingAddress: Address;
}

export interface NewOrder {
  idempotencyKey: string;
  items: { productId: string; quantity: number }[];
  shippingAddress: Address;
}
