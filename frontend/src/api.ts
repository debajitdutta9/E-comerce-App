import type {
  Address,
  AddressInput,
  AdminCustomer,
  AdminDashboard,
  AdminBanner,
  AdminCoupon,
  AdminOrder,
  AdminBrand,
  AdminBrandInput,
  AdminCategory,
  AdminCategoryInput,
  AdminProduct,
  AdminProductInput,
  ApiCart,
  AuthSession,
  Category,
  Order,
  Product,
  ProductPage,
  Review,
  Storefront,
  User,
} from "./types";

function authHeader(): Record<string, string> {
  const token = localStorage.getItem("shopnest-session");
  if (!token) return {};
  try {
    const session = JSON.parse(token) as AuthSession;
    return session.token ? { Authorization: `Bearer ${session.token}` } : {};
  } catch (error) {
    console.warn("Could not read the SHOPNEST sign-in session for an API request.", error);
    return {};
  }
}

async function getJson<T>(url: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(url, { signal, headers: authHeader() });
  if (!response.ok) {
    throw new Error(await responseMessage(response));
  }
  return response.json() as Promise<T>;
}

async function responseMessage(response: Response): Promise<string> {
  const detail = await response.text();
  try {
    const body = JSON.parse(detail) as { detail?: string; message?: string };
    return body.detail ?? body.message ?? detail ?? `Request failed with status ${response.status}`;
  } catch {
    return detail || `Request failed with status ${response.status}`;
  }
}

async function postJson<T>(url: string, body: object): Promise<T> {
  const response = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json", ...authHeader() },
    body: JSON.stringify(body),
  });
  if (!response.ok) {
    throw new Error(await responseMessage(response));
  }
  return response.json() as Promise<T>;
}

export const shopnestApi = {
  getStorefront(signal?: AbortSignal) {
    return getJson<Storefront>("/api/storefront", signal);
  },
  getCategories(signal?: AbortSignal) {
    return getJson<Category[]>("/api/categories", signal);
  },
  getProducts(params: URLSearchParams, signal?: AbortSignal) {
    return getJson<ProductPage>(`/api/products?${params.toString()}`, signal);
  },
  getProduct(slug: string, signal?: AbortSignal) {
    return getJson<Product>(`/api/products/${encodeURIComponent(slug)}`, signal);
  },
  getReviews(slug: string, signal?: AbortSignal) {
    return getJson<Review[]>(`/api/products/${encodeURIComponent(slug)}/reviews`, signal);
  },
  submitReview(slug: string, rating: number, title: string, body: string) {
    return postJson<Review>(`/api/products/${encodeURIComponent(slug)}/reviews`, { rating, title, body });
  },
  login(email: string, password: string) {
    return postJson<AuthSession>("/api/auth/login", { email, password });
  },
  register(fullName: string, email: string, password: string, phone: string) {
    return postJson<AuthSession>("/api/auth/register", { fullName, email, password, phone: phone || null });
  },
  getProfile() {
    return getJson<User>("/api/auth/me");
  },
  async changePassword(currentPassword: string, newPassword: string) {
    const response = await fetch("/api/auth/password", {
      method: "PUT",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ currentPassword, newPassword }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
  },
  getCart(coupon?: string) {
    const query = coupon ? `?coupon=${encodeURIComponent(coupon)}` : "";
    return getJson<ApiCart>(`/api/cart${query}`);
  },
  addCartItem(productId: number, size?: string, color?: string, quantity = 1) {
    return postJson<ApiCart>("/api/cart/items", { productId, size, color, quantity });
  },
  async setCartQuantity(itemId: number, quantity: number) {
    const response = await fetch(`/api/cart/items/${itemId}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ quantity }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<ApiCart>;
  },
  async removeCartItem(itemId: number) {
    const response = await fetch(`/api/cart/items/${itemId}`, {
      method: "DELETE",
      headers: authHeader(),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<ApiCart>;
  },
  getAddresses() {
    return getJson<Address[]>("/api/account/addresses");
  },
  addAddress(input: AddressInput) {
    return postJson<Address>("/api/account/addresses", input);
  },
  async updateAddress(id: number, input: AddressInput) {
    const response = await fetch(`/api/account/addresses/${id}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify(input),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<Address>;
  },
  async deleteAddress(id: number) {
    const response = await fetch(`/api/account/addresses/${id}`, {
      method: "DELETE",
      headers: authHeader(),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<Address[]>;
  },
  placeOrder(addressId: number, paymentMethod: string, couponCode?: string | null) {
    return postJson<Order>("/api/orders", { addressId, paymentMethod, couponCode });
  },
  getOrders() {
    return getJson<Order[]>("/api/orders");
  },
  getOrder(orderNumber: string) {
    return getJson<Order>(`/api/orders/${encodeURIComponent(orderNumber)}`);
  },
  cancelOrder(orderNumber: string) {
    return postJson<Order>(`/api/orders/${encodeURIComponent(orderNumber)}/cancel`, {});
  },
  getWishlist() {
    return getJson<Product[]>("/api/wishlist");
  },
  addWishlistProduct(productId: number) {
    return postJson<Product[]>(`/api/wishlist/${productId}`, {});
  },
  async removeWishlistProduct(productId: number) {
    const response = await fetch(`/api/wishlist/${productId}`, {
      method: "DELETE",
      headers: authHeader(),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<Product[]>;
  },
  getAdminDashboard() {
    return getJson<AdminDashboard>("/api/admin/dashboard");
  },
  getAdminProducts(query = "") {
    return getJson<{ content: AdminProduct[]; page: number; size: number; totalElements: number }>(
      `/api/admin/products?q=${encodeURIComponent(query)}&size=100`);
  },
  getAdminBrands() {
    return getJson<AdminBrand[]>("/api/admin/brands");
  },
  getAdminCategories() {
    return getJson<AdminCategory[]>("/api/admin/categories");
  },
  createAdminCategory(input: AdminCategoryInput) {
    return postJson<AdminCategory>("/api/admin/categories", input);
  },
  async updateAdminCategory(id: number, input: AdminCategoryInput) {
    const response = await fetch(`/api/admin/categories/${id}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify(input),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminCategory>;
  },
  createAdminBrand(input: AdminBrandInput) {
    return postJson<AdminBrand>("/api/admin/brands", input);
  },
  async updateAdminBrand(id: number, input: AdminBrandInput) {
    const response = await fetch(`/api/admin/brands/${id}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify(input),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminBrand>;
  },
  async uploadAdminImage(image: File) {
    const form = new FormData();
    form.append("image", image);
    const response = await fetch("/api/admin/images", {
      method: "POST",
      headers: authHeader(),
      body: form,
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<{ imageUrl: string }>;
  },
  createAdminProduct(input: AdminProductInput) {
    return postJson<AdminProduct>("/api/admin/products", input);
  },
  async updateAdminProduct(id: number, input: AdminProductInput) {
    const response = await fetch(`/api/admin/products/${id}`, {
      method: "PUT",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify(input),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminProduct>;
  },
  async updateAdminStock(id: number, quantity: number) {
    const response = await fetch(`/api/admin/products/${id}/stock`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ quantity }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminProduct>;
  },
  async deactivateAdminProduct(id: number) {
    const response = await fetch(`/api/admin/products/${id}`, {
      method: "DELETE",
      headers: authHeader(),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
  },
  getAdminOrders(query = "", status = "") {
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    if (status) params.set("status", status);
    return getJson<AdminOrder[]>(`/api/admin/orders?${params.toString()}`);
  },
  async updateAdminOrder(orderNumber: string, status: string) {
    const response = await fetch(`/api/admin/orders/${encodeURIComponent(orderNumber)}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ status }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminOrder>;
  },
  getAdminCustomers(query = "", status = "") {
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    if (status) params.set("status", status);
    return getJson<AdminCustomer[]>(`/api/admin/customers?${params.toString()}`);
  },
  async updateAdminCustomer(id: number, status: string) {
    const response = await fetch(`/api/admin/customers/${id}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ status }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminCustomer>;
  },
  getAdminCoupons() {
    return getJson<AdminCoupon[]>("/api/admin/coupons");
  },
  createAdminCoupon(input: Omit<AdminCoupon, "id" | "active">) {
    return postJson<AdminCoupon>("/api/admin/coupons", input);
  },
  async setAdminCouponActive(id: number, active: boolean) {
    const response = await fetch(`/api/admin/coupons/${id}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ active }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminCoupon>;
  },
  getAdminBanners() {
    return getJson<AdminBanner[]>("/api/admin/banners");
  },
  createAdminBanner(input: Omit<AdminBanner, "id" | "active">) {
    return postJson<AdminBanner>("/api/admin/banners", input);
  },
  async setAdminBannerActive(id: number, active: boolean) {
    const response = await fetch(`/api/admin/banners/${id}`, {
      method: "PATCH",
      headers: { "Content-Type": "application/json", ...authHeader() },
      body: JSON.stringify({ active }),
    });
    if (!response.ok) throw new Error(await responseMessage(response));
    return response.json() as Promise<AdminBanner>;
  },
};
