export interface Category {
  id: number;
  name: string;
  slug: string;
  description: string;
  imageUrl: string;
}

export interface Banner {
  id: number;
  title: string;
  subtitle: string;
  imageUrl: string;
  linkUrl: string;
  position: string;
}

export interface Product {
  id: number;
  name: string;
  slug: string;
  description: string;
  sku: string;
  brand: string;
  brandSlug: string;
  category: string;
  categorySlug: string;
  imageUrl: string;
  price: number;
  discountPrice: number | null;
  stockQuantity: number;
  rating: number;
  reviewCount: number;
  sizes: string[];
  colors: string[];
  specifications: Record<string, string>;
  featured: boolean;
  bestSeller: boolean;
}

export interface ProductPage {
  content: Product[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface Storefront {
  banners: Banner[];
  categories: Category[];
  featuredProducts: Product[];
  bestSellers: Product[];
}

export interface Review {
  id: number;
  rating: number;
  title: string;
  body: string;
  createdAt: string;
  customerName: string;
}

export interface User {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  roles: string[];
}

export interface AuthSession {
  token: string;
  user: User;
}

export interface ApiCartLine {
  itemId: number;
  productId: number;
  variantId: number | null;
  productName: string;
  slug: string;
  brand: string;
  imageUrl: string;
  unitPrice: number;
  availableStock: number;
  size: string | null;
  color: string | null;
  quantity: number;
}

export interface ApiCart {
  items: ApiCartLine[];
  subtotal: number;
  discount: number;
  shipping: number;
  tax: number;
  total: number;
  couponCode: string | null;
}

export interface Address {
  id: number;
  label: string;
  recipientName: string;
  phone: string;
  line1: string;
  line2: string | null;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  defaultAddress: boolean;
}

export interface AddressInput {
  label: string;
  recipientName: string;
  phone: string;
  line1: string;
  line2: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  defaultAddress: boolean;
}

export interface Order {
  orderNumber: string;
  status: string;
  subtotal: number;
  discount: number;
  shipping: number;
  tax: number;
  total: number;
  itemCount: number;
}

export interface AdminProduct {
  id: number;
  name: string;
  description: string;
  sku: string;
  slug: string;
  price: number;
  discountPrice: number | null;
  stockQuantity: number;
  active: boolean;
  featured: boolean;
  bestSeller: boolean;
  category: string;
  brand: string;
  imageUrl: string;
}

export interface AdminDashboard {
  metrics: {
    revenue: number;
    totalOrders: number;
    customers: number;
    products: number;
    pendingOrders: number;
    deliveredOrders: number;
    lowStock: number;
  };
  monthlyRevenue: { month: string; revenue: number; orderCount: number }[];
  recentOrders: { orderNumber: string; customerName: string; status: string; total: number; createdAt: string }[];
}

export interface AdminOrder {
  orderNumber: string;
  customerName: string;
  status: string;
  total: number;
  createdAt: string;
}

export interface AdminCustomer {
  id: number;
  fullName: string;
  email: string;
  phone: string | null;
  status: string;
  createdAt: string;
  orderCount: number;
  spend: number;
}

export interface AdminCategory extends Category {
  active: boolean;
}

export interface AdminBrand {
  id: number;
  name: string;
  slug: string;
  logoUrl: string | null;
}

export interface AdminCategoryInput {
  name: string;
  description: string;
  imageUrl: string;
  active: boolean;
}

export interface AdminBrandInput {
  name: string;
  logoUrl: string;
}

export interface AdminProductInput {
  name: string;
  description: string;
  sku: string;
  brandId: number;
  categoryId: number;
  imageUrl: string;
  price: number;
  discountPrice: number | null;
  stockQuantity: number;
  sizes: string[];
  colors: string[];
  specifications: Record<string, string>;
  featured: boolean;
  bestSeller: boolean;
}

export interface AdminCoupon {
  id: number;
  code: string;
  description: string;
  discountType: string;
  discountValue: number;
  minimumOrder: number;
  usageLimit: number;
  startsAt: string;
  expiresAt: string;
  active: boolean;
}

export interface AdminBanner {
  id: number;
  title: string;
  subtitle: string;
  imageUrl: string;
  linkUrl: string;
  position: string;
  active: boolean;
  startsAt: string;
  expiresAt: string;
}
