import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from "react";
import {
  ArrowRight,
  Check,
  Heart,
  Menu,
  Minus,
  Plus,
  Search,
  ShoppingBag,
  SlidersHorizontal,
  Sparkles,
  Star,
  Trash2,
  Truck,
  X,
} from "lucide-react";
import { Link, Navigate, NavLink, Route, Routes, useNavigate, useParams, useSearchParams } from "react-router-dom";
import { useDispatch, useSelector } from "react-redux";
import { shopnestApi } from "./api";
import { clearSession, setSession, updateUser } from "./authSlice";
import { addToCart, clearCart, lineKey, removeFromCart, setCartQuantity, setServerCart, type AddToCartPayload } from "./cartSlice";
import { clearWishlist, setServerWishlist, toggleWishlist } from "./wishlistSlice";
import type { AppDispatch, RootState } from "./store";
import type {
  Address,
  AddressInput,
  AdminBanner,
  AdminBrand,
  AdminBrandInput,
  AdminCategory,
  AdminCategoryInput,
  AdminCoupon,
  AdminCustomer,
  AdminDashboard,
  AdminOrder,
  AdminProduct,
  AdminProductInput,
  Category,
  Order,
  Product,
  ProductPage,
  Review,
  Storefront,
} from "./types";

const inr = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });

function priceOf(product: Product): number {
  return product.discountPrice ?? product.price;
}

function useShopDispatch() {
  return useDispatch<AppDispatch>();
}

async function toggleSavedProduct(
  product: Product,
  signedIn: boolean,
  alreadySaved: boolean,
  dispatch: AppDispatch,
) {
  if (!signedIn) {
    dispatch(toggleWishlist(product));
    return;
  }
  try {
    const saved = alreadySaved
      ? await shopnestApi.removeWishlistProduct(product.id)
      : await shopnestApi.addWishlistProduct(product.id);
    dispatch(setServerWishlist(saved));
  } catch (error) {
    window.alert(error instanceof Error ? error.message : "Could not update your wishlist.");
  }
}

function Header() {
  const dispatch = useShopDispatch();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);
  const [categories, setCategories] = useState<Category[]>([]);
  const user = useSelector((state: RootState) => state.auth.user);
  const cartCount = useSelector((state: RootState) =>
    user
      ? state.cart.serverCart?.items.reduce((total, item) => total + item.quantity, 0) ?? 0
      : state.cart.items.reduce((total, item) => total + item.quantity, 0));
  const wishlistCount = useSelector((state: RootState) => user
    ? state.wishlist.serverProducts?.length ?? 0
    : state.wishlist.products.length);
  const canManageStore = user?.roles.some((role) => role === "ADMIN" || role === "STAFF") ?? false;
  const [query, setQuery] = useState("");
  const [suggestions, setSuggestions] = useState<Product[]>([]);
  const [searchOpen, setSearchOpen] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    shopnestApi.getCategories(controller.signal)
      .then(setCategories)
      .catch((error: unknown) => {
        if (!controller.signal.aborted) console.error("Could not load category navigation.", error);
      });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (!user) {
      dispatch(setServerCart(null));
      dispatch(setServerWishlist(null));
      return;
    }
    shopnestApi.getCart()
      .then((cart) => dispatch(setServerCart(cart)))
      .catch((error: unknown) => console.error("Could not load your saved bag.", error));
    shopnestApi.getWishlist()
      .then((products) => dispatch(setServerWishlist(products)))
      .catch((error: unknown) => console.error("Could not load your saved wishlist.", error));
  }, [dispatch, user?.id]);

  useEffect(() => {
    const trimmed = query.trim();
    if (trimmed.length < 2) {
      setSuggestions([]);
      return;
    }

    const controller = new AbortController();
    const timer = window.setTimeout(() => {
      const params = new URLSearchParams({ q: trimmed, size: "5" });
      shopnestApi.getProducts(params, controller.signal)
        .then((result) => setSuggestions(result.content))
        .catch((error: unknown) => {
          if (!controller.signal.aborted) {
            console.error("Could not load product search suggestions.", error);
            setSuggestions([]);
          }
        });
    }, 220);

    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [query]);

  function submitSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmed = query.trim();
    navigate(trimmed ? `/products?q=${encodeURIComponent(trimmed)}` : "/products");
    setSearchOpen(false);
  }

  async function handleQuickAdd(product: Product) {
    const payload: AddToCartPayload = {
      product,
      size: product.sizes[0],
      color: product.colors[0],
    };
    if (user) {
      try {
        dispatch(setServerCart(await shopnestApi.addCartItem(product.id, payload.size, payload.color)));
      } catch (error) {
        window.alert(error instanceof Error ? error.message : "Could not add this item to your bag.");
        return;
      }
    } else {
      dispatch(addToCart(payload));
    }
    setSearchOpen(false);
  }

  return (
    <header className="site-header">
      <div className="utility-bar">
        <span>Thoughtful finds, delivered with care</span>
        <span>Complimentary delivery on orders over ₹2,000</span>
      </div>
      <div className="header-main">
        <button className="icon-button mobile-menu" type="button" aria-label="Browse categories" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>
          {menuOpen ? <X size={21} /> : <Menu size={21} />}
        </button>
        <Link className="brand-mark" to="/" aria-label="SHOPNEST home">
          shopnest<span>.</span>
        </Link>
        <form className="search-box" onSubmit={submitSearch} role="search">
          <Search size={18} aria-hidden="true" />
          <input
            aria-label="Search products"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onFocus={() => setSearchOpen(true)}
            onBlur={() => window.setTimeout(() => setSearchOpen(false), 140)}
            placeholder="Search for something lovely..."
          />
          {query && (
            <button className="search-clear" type="button" aria-label="Clear search" onClick={() => setQuery("")}>
              <X size={16} />
            </button>
          )}
          {searchOpen && suggestions.length > 0 && (
            <div className="search-suggestions">
              <span className="suggestions-label">PRODUCTS</span>
              {suggestions.map((product) => (
                <div className="suggestion-row" key={product.id}>
                  <Link to={`/products/${product.slug}`} onClick={() => setSearchOpen(false)}>
                    <img src={product.imageUrl} alt="" />
                    <span>{product.name}<small>{product.brand} · {inr.format(priceOf(product))}</small></span>
                  </Link>
                  <button type="button" aria-label={`Add ${product.name} to bag`} onClick={() => handleQuickAdd(product)}>
                    <Plus size={16} />
                  </button>
                </div>
              ))}
              <button className="all-results" type="submit">View all results <ArrowRight size={14} /></button>
            </div>
          )}
        </form>
        <div className="header-actions">
          {canManageStore && <NavLink className="header-action admin-header-link" to="/admin" aria-label="Admin workspace"><span>Admin</span></NavLink>}
          <NavLink className="header-action account-action" to={user ? "/account" : "/login"} aria-label={user ? "Your account" : "Sign in"}>
            <span className="account-initial">{user ? user.fullName.charAt(0).toUpperCase() : "A"}</span>
            <span>{user ? user.fullName.split(" ")[0] : "Sign in"}</span>
          </NavLink>
          <NavLink className="header-action wishlist-action" to="/wishlist" aria-label={`Wishlist, ${wishlistCount} items`}>
            <Heart size={21} />
            <span>Wishlist</span>
            {wishlistCount > 0 && <b>{wishlistCount}</b>}
          </NavLink>
          <NavLink className="header-action bag-action" to="/cart" aria-label={`Shopping bag, ${cartCount} items`}>
            <ShoppingBag size={21} />
            <span>Bag</span>
            {cartCount > 0 && <b>{cartCount}</b>}
          </NavLink>
        </div>
      </div>
      <nav className={`category-nav ${menuOpen ? "mobile-menu-open" : ""}`} aria-label="Shop categories">
        <NavLink to="/products" onClick={() => setMenuOpen(false)}>Discover</NavLink>
        {categories.map((category) => (
          <Link key={category.id} to={`/category/${category.slug}`} onClick={() => setMenuOpen(false)}>{category.name}</Link>
        ))}
        <Link className="nav-deals" to="/products?sort=price-asc" onClick={() => setMenuOpen(false)}>Everyday finds <Sparkles size={13} /></Link>
      </nav>
    </header>
  );
}

function Footer() {
  return (
    <footer className="site-footer">
      <div className="footer-top">
        <div>
          <Link className="brand-mark footer-brand" to="/">shopnest<span>.</span></Link>
          <p>Good finds, chosen with care.<br />A little more considered, every day.</p>
        </div>
        <div className="footer-links">
          <div><strong>EXPLORE</strong><Link to="/products">All products</Link><Link to="/wishlist">Your wishlist</Link><Link to="/cart">Shopping bag</Link></div>
          <div><strong>SHOPNEST</strong><a href="mailto:hello@shopnest.example">Contact us</a><span>Thoughtfully yours, always.</span></div>
        </div>
      </div>
      <div className="footer-bottom"><span>© 2026 SHOPNEST DEMO</span><span>Secure shopping · Easy returns · Made for what moves you</span></div>
    </footer>
  );
}

function Layout({ children }: { children: ReactNode }) {
  return <><Header /><main className="main-content">{children}</main><Footer /></>;
}

function LoadingState({ label = "Finding good things for you..." }: { label?: string }) {
  return (
    <div className="loading-state" role="status">
      <span className="loading-dot" />
      <span>{label}</span>
    </div>
  );
}

function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="error-state" role="alert">
      <span className="error-mark">!</span>
      <strong>We couldn't load this just now.</strong>
      <p>{message}</p>
      {onRetry && <button className="button button-secondary" type="button" onClick={onRetry}>Try again</button>}
    </div>
  );
}

function ProductCard({ product }: { product: Product }) {
  const dispatch = useShopDispatch();
  const user = useSelector((state: RootState) => state.auth.user);
  const wished = useSelector((state: RootState) => user
    ? state.wishlist.serverProducts?.some((item) => item.id === product.id) ?? false
    : state.wishlist.products.some((item) => item.id === product.id));
  const [added, setAdded] = useState(false);
  const [addError, setAddError] = useState("");

  async function add() {
    setAddError("");
    try {
      if (user) {
        dispatch(setServerCart(await shopnestApi.addCartItem(product.id, product.sizes[0], product.colors[0])));
      } else {
        dispatch(addToCart({ product, size: product.sizes[0], color: product.colors[0] }));
      }
      setAdded(true);
      window.setTimeout(() => setAdded(false), 1500);
    } catch (error) {
      setAddError(error instanceof Error ? error.message : "Could not add this item to your bag.");
    }
  }

  return (
    <article className="product-card">
      <div className="product-image-wrap">
        <Link className="product-image-link" to={`/products/${product.slug}`} aria-label={`View ${product.name}`}>
          <img
            className="product-image"
            src={product.imageUrl}
            alt={product.name}
            loading="lazy"
            onError={(event) => event.currentTarget.classList.add("image-unavailable")}
          />
        </Link>
        {product.discountPrice !== null && <span className="sale-tag">A GOOD DEAL</span>}
        {product.bestSeller && <span className="product-tag">BESTSELLER</span>}
        <button
          className={`favorite-button ${wished ? "is-favorite" : ""}`}
          type="button"
          aria-label={wished ? `Remove ${product.name} from wishlist` : `Add ${product.name} to wishlist`}
          aria-pressed={wished}
          onClick={() => void toggleSavedProduct(product, Boolean(user), wished, dispatch)}
        >
          <Heart size={18} fill={wished ? "currentColor" : "none"} />
        </button>
        <button className="quick-add" type="button" onClick={add} disabled={product.stockQuantity < 1}>
          {added ? <><Check size={15} /> Added to bag</> : <><Plus size={16} /> Quick add</>}
        </button>
      </div>
      <div className="product-meta">
        <span>{product.brand}</span>
        <span className="rating"><Star size={13} fill="currentColor" /> {product.rating.toFixed(1)} <small>({product.reviewCount})</small></span>
      </div>
      <Link className="product-name" to={`/products/${product.slug}`}>{product.name}</Link>
      <div className="product-pricing">
        <strong>{inr.format(priceOf(product))}</strong>
        {product.discountPrice !== null && <del>{inr.format(product.price)}</del>}
      </div>
      {addError && <p className="inline-notice" role="alert">{addError}</p>}
    </article>
  );
}

function ProductGrid({ products, emptyMessage }: { products: Product[]; emptyMessage: string }) {
  if (products.length === 0) {
    return <div className="empty-state"><ShoppingBag size={28} /><strong>{emptyMessage}</strong><Link to="/products">Explore all finds <ArrowRight size={15} /></Link></div>;
  }
  return <div className="product-grid">{products.map((product) => <ProductCard key={product.id} product={product} />)}</div>;
}

function HomePage() {
  const [storefront, setStorefront] = useState<Storefront | null>(null);
  const [error, setError] = useState("");
  const [bannerIndex, setBannerIndex] = useState(0);

  function load() {
    const controller = new AbortController();
    setError("");
    shopnestApi.getStorefront(controller.signal)
      .then(setStorefront)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(reason instanceof Error ? reason.message : "Storefront is unavailable.");
      });
    return () => controller.abort();
  }

  useEffect(() => load(), []);
  useEffect(() => {
    if (!storefront || storefront.banners.length < 2) return;
    const timer = window.setInterval(() => setBannerIndex((index) => (index + 1) % storefront.banners.length), 7000);
    return () => window.clearInterval(timer);
  }, [storefront]);

  if (error) return <Layout><ErrorState message={error} onRetry={() => { void load(); }} /></Layout>;
  if (!storefront) return <Layout><LoadingState /></Layout>;

  const hero = storefront.banners[bannerIndex];
  return (
    <Layout>
      <section className="hero-section">
        {hero && (
          <div className="hero-panel" style={{ backgroundImage: `linear-gradient(90deg, rgb(31 38 32 / 78%), rgb(31 38 32 / 8%)), url("${hero.imageUrl}")` }}>
            <div className="hero-copy">
              <span className="eyebrow-light"><Sparkles size={14} /> THE SHOPNEST EDIT</span>
              <h1>{hero.title}<br /><em>for everyday.</em></h1>
              <p>{hero.subtitle}</p>
              <Link className="button button-light" to={hero.linkUrl}>Explore the edit <ArrowRight size={16} /></Link>
            </div>
            <div className="hero-count">{String(bannerIndex + 1).padStart(2, "0")} <span>/ {String(storefront.banners.length).padStart(2, "0")}</span></div>
          </div>
        )}
        <div className="trust-strip">
          <span><Truck size={17} /> Free delivery over ₹2,000</span>
          <span><Check size={17} /> Thoughtfully selected</span>
          <span><Check size={17} /> Easy 7-day returns</span>
        </div>
      </section>

      <section className="section category-section">
        <div className="section-heading">
          <div><span className="section-kicker">A GOOD PLACE TO START</span><h2>Find your kind of thing</h2></div>
          <Link className="text-link" to="/products">All categories <ArrowRight size={15} /></Link>
        </div>
        <div className="category-grid">
          {storefront.categories.map((category) => (
            <Link className="category-tile" key={category.id} to={`/category/${category.slug}`}>
              <img src={category.imageUrl} alt="" loading="lazy" onError={(event) => event.currentTarget.classList.add("image-unavailable")} />
              <span>{category.name}<ArrowRight size={14} /></span>
            </Link>
          ))}
        </div>
      </section>

      <section className="section products-section">
        <div className="section-heading">
          <div><span className="section-kicker">CHOSEN WITH CARE</span><h2>Little things, loved a lot</h2></div>
          <Link className="text-link" to="/products?sort=rating">See everything <ArrowRight size={15} /></Link>
        </div>
        <ProductGrid products={storefront.featuredProducts} emptyMessage="New favourites are on their way." />
      </section>

      <section className="editorial-banner">
        <div><span className="section-kicker">GOOD EVERYDAY ENERGY</span><h2>Find something that<br /><em>feels like you.</em></h2></div>
        <Link className="button button-dark" to="/products">Shop the collection <ArrowRight size={16} /></Link>
      </section>

      <section className="section products-section best-sellers-section">
        <div className="section-heading">
          <div><span className="section-kicker">THE COMMUNITY LIKES THESE</span><h2>Most-loved right now</h2></div>
          <Link className="text-link" to="/products?sort=popularity">Shop bestsellers <ArrowRight size={15} /></Link>
        </div>
        <ProductGrid products={storefront.bestSellers} emptyMessage="Bestsellers will appear here." />
      </section>

      <section className="newsletter-band">
        <div><span className="section-kicker">A NOTE FROM SHOPNEST</span><h2>Good things in your inbox.</h2><p>Product edits, new arrivals, and a little inspiration.</p></div>
        <a className="button button-outline-light" href="mailto:hello@shopnest.example">Say hello <ArrowRight size={16} /></a>
      </section>
    </Layout>
  );
}

function CatalogPage() {
  const { slug } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();
  const queryString = searchParams.toString();
  const [products, setProducts] = useState<ProductPage | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [error, setError] = useState("");
  const [filters, setFilters] = useState({
    q: searchParams.get("q") ?? "",
    category: slug ?? searchParams.get("category") ?? "",
    minPrice: searchParams.get("minPrice") ?? "",
    maxPrice: searchParams.get("maxPrice") ?? "",
    minRating: searchParams.get("minRating") ?? "",
    sort: searchParams.get("sort") ?? "popularity",
    inStock: searchParams.get("inStock") === "true",
  });

  useEffect(() => {
    const controller = new AbortController();
    setError("");
    const params = new URLSearchParams(queryString);
    if (slug) params.set("category", slug);
    shopnestApi.getProducts(params, controller.signal)
      .then(setProducts)
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(reason instanceof Error ? reason.message : "Products are unavailable.");
      });
    shopnestApi.getCategories(controller.signal).then(setCategories).catch((reason: unknown) => {
      if (!controller.signal.aborted) console.error("Could not load catalog categories.", reason);
    });
    return () => controller.abort();
  }, [queryString, slug]);

  useEffect(() => {
    setFilters({
      q: searchParams.get("q") ?? "",
      category: slug ?? searchParams.get("category") ?? "",
      minPrice: searchParams.get("minPrice") ?? "",
      maxPrice: searchParams.get("maxPrice") ?? "",
      minRating: searchParams.get("minRating") ?? "",
      sort: searchParams.get("sort") ?? "popularity",
      inStock: searchParams.get("inStock") === "true",
    });
  }, [queryString, searchParams, slug]);

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const params = new URLSearchParams();
    if (filters.q.trim()) params.set("q", filters.q.trim());
    if (filters.category) params.set("category", filters.category);
    if (filters.minPrice) params.set("minPrice", filters.minPrice);
    if (filters.maxPrice) params.set("maxPrice", filters.maxPrice);
    if (filters.minRating) params.set("minRating", filters.minRating);
    if (filters.sort) params.set("sort", filters.sort);
    if (filters.inStock) params.set("inStock", "true");
    params.set("page", "0");
    setSearchParams(params);
  }

  const activeCategory = categories.find((category) => category.slug === (slug ?? searchParams.get("category")));
  const title = activeCategory?.name ?? (searchParams.get("q") ? `Results for “${searchParams.get("q")}”` : "All the good finds");

  return (
    <Layout>
      <section className="catalog-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><span>Shop</span>{activeCategory && <><span>/</span><span>{activeCategory.name}</span></>}</div>
        <div className="catalog-title-row">
          <div><span className="section-kicker">MADE FOR WHAT MOVES YOU</span><h1>{title}</h1><p>{products?.totalElements ?? 0} considered finds, ready to explore.</p></div>
          <label className="sort-control"><SlidersHorizontal size={16} /><span>Sort by</span>
            <select value={filters.sort} onChange={(event) => {
              const next = new URLSearchParams(queryString);
              next.set("sort", event.target.value);
              next.set("page", "0");
              setSearchParams(next);
            }}>
              <option value="popularity">Popularity</option>
              <option value="price-asc">Price: low to high</option>
              <option value="price-desc">Price: high to low</option>
              <option value="newest">Newest</option>
              <option value="rating">Top rated</option>
            </select>
          </label>
        </div>
        <div className="catalog-layout">
          <aside className="filter-panel">
            <div className="filter-heading"><strong>Refine your search</strong><SlidersHorizontal size={17} /></div>
            <form onSubmit={applyFilters}>
              <label className="filter-label">Search<input value={filters.q} onChange={(event) => setFilters({ ...filters, q: event.target.value })} placeholder="What are you looking for?" /></label>
              <label className="filter-label">Category<select value={filters.category} onChange={(event) => setFilters({ ...filters, category: event.target.value })}><option value="">Everything</option>{categories.map((category) => <option key={category.id} value={category.slug}>{category.name}</option>)}</select></label>
              <div className="filter-group"><span>Price range</span><div className="price-inputs"><label><span>Min ₹</span><input inputMode="numeric" min="0" type="number" value={filters.minPrice} onChange={(event) => setFilters({ ...filters, minPrice: event.target.value })} /></label><label><span>Max ₹</span><input inputMode="numeric" min="0" type="number" value={filters.maxPrice} onChange={(event) => setFilters({ ...filters, maxPrice: event.target.value })} /></label></div></div>
              <label className="filter-label">Customer rating<select value={filters.minRating} onChange={(event) => setFilters({ ...filters, minRating: event.target.value })}><option value="">Any rating</option><option value="4">4★ & up</option><option value="4.5">4.5★ & up</option></select></label>
              <label className="availability-filter"><input type="checkbox" checked={filters.inStock} onChange={(event) => setFilters({ ...filters, inStock: event.target.checked })} /><span>Available now</span></label>
              <button className="button button-dark filter-submit" type="submit">Apply filters <ArrowRight size={15} /></button>
              <button className="filter-reset" type="button" onClick={() => { setFilters({ q: "", category: slug ?? "", minPrice: "", maxPrice: "", minRating: "", sort: "popularity", inStock: false }); setSearchParams(slug ? { category: slug } : {}); }}>Clear all filters</button>
            </form>
          </aside>
          <div className="catalog-results">
            {error ? <ErrorState message={error} /> : !products ? <LoadingState /> : (
              <>
                <div className="results-summary"><span>{products.totalElements} products</span><span>Thoughtfully selected, just for you</span></div>
                <ProductGrid products={products.content} emptyMessage="Nothing matched those filters. Try widening your search." />
                {products.totalPages > 1 && (
                  <nav className="pagination" aria-label="Product pages">
                    <button type="button" disabled={products.page === 0} onClick={() => { const next = new URLSearchParams(queryString); next.set("page", String(products.page - 1)); setSearchParams(next); }}>Previous</button>
                    <span>Page {products.page + 1} of {products.totalPages}</span>
                    <button type="button" disabled={products.page + 1 >= products.totalPages} onClick={() => { const next = new URLSearchParams(queryString); next.set("page", String(products.page + 1)); setSearchParams(next); }}>Next</button>
                  </nav>
                )}
              </>
            )}
          </div>
        </div>
      </section>
    </Layout>
  );
}

function ProductPageView() {
  const { slug = "" } = useParams();
  const dispatch = useShopDispatch();
  const user = useSelector((state: RootState) => state.auth.user);
  const [product, setProduct] = useState<Product | null>(null);
  const [error, setError] = useState("");
  const [reviews, setReviews] = useState<Review[]>([]);
  const [selectedSize, setSelectedSize] = useState("");
  const [selectedColor, setSelectedColor] = useState("");
  const [notice, setNotice] = useState("");
  const [reviewForm, setReviewForm] = useState({ rating: 5, title: "", body: "" });
  const [reviewError, setReviewError] = useState("");
  const [reviewBusy, setReviewBusy] = useState(false);
  const wished = useSelector((state: RootState) => user
    ? state.wishlist.serverProducts?.some((item) => item.slug === slug) ?? false
    : state.wishlist.products.some((item) => item.slug === slug));

  useEffect(() => {
    const controller = new AbortController();
    setError("");
    Promise.all([shopnestApi.getProduct(slug, controller.signal), shopnestApi.getReviews(slug, controller.signal)])
      .then(([result, customerReviews]) => {
        setProduct(result);
        setReviews(customerReviews);
        setSelectedSize(result.sizes[0] ?? "");
        setSelectedColor(result.colors[0] ?? "");
      })
      .catch((reason: unknown) => {
        if (!controller.signal.aborted) setError(reason instanceof Error ? reason.message : "Product is unavailable.");
      });
    return () => controller.abort();
  }, [slug]);

  if (error) return <Layout><ErrorState message={error} /></Layout>;
  if (!product) return <Layout><LoadingState label="Opening the product details..." /></Layout>;

  async function add() {
    if (product!.sizes.length > 0 && !selectedSize) {
      setNotice("Choose a size before adding this item.");
      return;
    }
    try {
      if (user) {
        dispatch(setServerCart(await shopnestApi.addCartItem(
          product!.id,
          selectedSize || undefined,
          selectedColor || undefined)));
      } else {
        dispatch(addToCart({ product: product!, size: selectedSize || undefined, color: selectedColor || undefined }));
      }
      setNotice("Added to your shopping bag.");
    } catch (reason) {
      setNotice(reason instanceof Error ? reason.message : "Could not add this item to your bag.");
    }
  }

  async function submitReview(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!user) return;
    setReviewBusy(true);
    setReviewError("");
    try {
      const review = await shopnestApi.submitReview(slug, reviewForm.rating, reviewForm.title, reviewForm.body);
      setReviews((current) => [review, ...current]);
      setReviewForm({ rating: 5, title: "", body: "" });
      setProduct(await shopnestApi.getProduct(slug));
    } catch (reason) {
      setReviewError(reason instanceof Error ? reason.message : "Could not submit your review.");
    } finally {
      setReviewBusy(false);
    }
  }

  return (
    <Layout>
      <section className="product-detail-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><Link to={`/category/${product.categorySlug}`}>{product.category}</Link><span>/</span><span>{product.name}</span></div>
        <div className="product-detail-grid">
          <div className="detail-image-wrap">
            <img src={product.imageUrl} alt={product.name} onError={(event) => event.currentTarget.classList.add("image-unavailable")} />
            <span className="image-caption">SHOPNEST · {product.category.toUpperCase()}</span>
          </div>
          <div className="detail-copy">
            <span className="section-kicker">{product.brand} · {product.category}</span>
            <h1>{product.name}</h1>
            <div className="detail-rating"><span><Star size={15} fill="currentColor" /> {product.rating.toFixed(1)}</span><a href="#reviews">{product.reviewCount} customer notes</a></div>
            <div className="detail-price"><strong>{inr.format(priceOf(product))}</strong>{product.discountPrice !== null && <><del>{inr.format(product.price)}</del><span>{Math.round((1 - product.discountPrice / product.price) * 100)}% off</span></>}</div>
            <p className="detail-description">{product.description}</p>
            <div className={`stock-note ${product.stockQuantity > 0 ? "available" : "unavailable"}`}>
              <span className="stock-dot" />{product.stockQuantity > 0 ? `${product.stockQuantity} available to ship` : "Currently out of stock"}
            </div>
            {product.sizes.length > 0 && <fieldset className="choice-group"><legend>Choose your size</legend><div>{product.sizes.map((size) => <button className={selectedSize === size ? "choice selected" : "choice"} type="button" key={size} onClick={() => setSelectedSize(size)}>{size}</button>)}</div></fieldset>}
            {product.colors.length > 0 && <fieldset className="choice-group"><legend>Colour · {selectedColor}</legend><div>{product.colors.map((color) => <button className={selectedColor === color ? "color-choice selected" : "color-choice"} type="button" key={color} onClick={() => setSelectedColor(color)}><span className={`swatch swatch-${color.toLowerCase()}`} />{color}</button>)}</div></fieldset>}
            <div className="detail-actions">
              <button className="button button-dark add-detail" type="button" disabled={product.stockQuantity < 1} onClick={add}><ShoppingBag size={17} /> Add to bag</button>
              <button className={`detail-wishlist ${wished ? "is-favorite" : ""}`} type="button" aria-label="Toggle wishlist" aria-pressed={wished} onClick={() => void toggleSavedProduct(product, Boolean(user), wished, dispatch)}><Heart size={19} fill={wished ? "currentColor" : "none"} /></button>
            </div>
            {notice && <p className="inline-notice" role="status">{notice}</p>}
            <div className="delivery-note"><Truck size={18} /><span><strong>Thoughtful delivery</strong><small>Free shipping over ₹2,000 · Easy 7-day returns</small></span></div>
            <div className="specifications"><h2>Details worth knowing</h2><p>{product.description}</p><dl>{Object.entries(product.specifications).map(([key, value]) => <div key={key}><dt>{key}</dt><dd>{value}</dd></div>)}</dl></div>
          </div>
        </div>
        <section className="review-placeholder" id="reviews">
          <span className="section-kicker">A GOOD WORD GOES A LONG WAY</span>
          <h2>Customer notes</h2>
          <p>Rated {product.rating.toFixed(1)} out of 5 from {product.reviewCount} shoppers.</p>
          {user ? (
            <form className="review-form" onSubmit={submitReview}>
              <label>Rating<select value={reviewForm.rating} onChange={(event) => setReviewForm({ ...reviewForm, rating: Number(event.target.value) })}><option value={5}>5 stars — Loved it</option><option value={4}>4 stars — Good</option><option value={3}>3 stars — It’s okay</option><option value={2}>2 stars — Not for me</option><option value={1}>1 star — Disappointed</option></select></label>
              <label>Review title<input required maxLength={160} value={reviewForm.title} onChange={(event) => setReviewForm({ ...reviewForm, title: event.target.value })} /></label>
              <label>Your note<textarea required maxLength={4000} rows={3} value={reviewForm.body} onChange={(event) => setReviewForm({ ...reviewForm, body: event.target.value })} /></label>
              {reviewError && <div className="form-error" role="alert">{reviewError}</div>}
              <button className="button button-secondary" type="submit" disabled={reviewBusy}>{reviewBusy ? "Sharing..." : "Share your note"}</button>
            </form>
          ) : <p><Link className="text-link" to="/login">Sign in to share a customer note <ArrowRight size={14} /></Link></p>}
          {reviews.length === 0 ? <p>No written reviews yet.</p> : reviews.map((review) => (
            <article className="review-card" key={review.id}>
              <div><strong>{review.title}</strong><span><Star size={12} fill="currentColor" /> {review.rating}/5</span></div>
              <p>{review.body}</p>
              <small>{review.customerName} · {new Date(review.createdAt).toLocaleDateString()}</small>
            </article>
          ))}
        </section>
      </section>
    </Layout>
  );
}

function CartPage() {
  const dispatch = useShopDispatch();
  const user = useSelector((state: RootState) => state.auth.user);
  const localItems = useSelector((state: RootState) => state.cart.items);
  const serverCart = useSelector((state: RootState) => state.cart.serverCart);
  const [coupon, setCoupon] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(Boolean(user && !serverCart));

  useEffect(() => {
    if (!user) {
      setLoading(false);
      return;
    }
    let active = true;
    setLoading(true);
    shopnestApi.getCart()
      .then((cart) => {
        if (active) dispatch(setServerCart(cart));
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : "Could not load your shopping bag.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [dispatch, user?.id]);

  const displayItems = useMemo(() => user
    ? (serverCart?.items ?? []).map((item) => ({
        key: `server:${item.itemId}`,
        itemId: item.itemId,
        productId: item.productId,
        name: item.productName,
        slug: item.slug,
        brand: item.brand,
        imageUrl: item.imageUrl,
        unitPrice: item.unitPrice,
        availableStock: item.availableStock,
        size: item.size ?? undefined,
        color: item.color ?? undefined,
        quantity: item.quantity,
      }))
    : localItems.map((item) => ({
        key: lineKey(item),
        itemId: null,
        productId: item.product.id,
        name: item.product.name,
        slug: item.product.slug,
        brand: item.product.brand,
        imageUrl: item.product.imageUrl,
        unitPrice: priceOf(item.product),
        availableStock: item.product.stockQuantity,
        size: item.size,
        color: item.color,
        quantity: item.quantity,
      })), [localItems, serverCart, user]);
  const subtotal = user ? serverCart?.subtotal ?? 0 : displayItems.reduce((sum, item) => sum + item.unitPrice * item.quantity, 0);
  const shipping = user ? serverCart?.shipping ?? 0 : subtotal === 0 || subtotal >= 2000 ? 0 : 99;
  const tax = user ? serverCart?.tax ?? 0 : Math.round(subtotal * 0.05);
  const discount = user ? serverCart?.discount ?? 0 : 0;
  const total = user ? serverCart?.total ?? 0 : subtotal + shipping + tax;

  async function refreshWithCoupon(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const cart = await shopnestApi.getCart(coupon.trim());
      dispatch(setServerCart(cart));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not apply this coupon.");
    }
  }

  async function changeServerQuantity(itemId: number, quantity: number) {
    setError("");
    try {
      const cart = quantity < 1
        ? await shopnestApi.removeCartItem(itemId)
        : await shopnestApi.setCartQuantity(itemId, quantity);
      dispatch(setServerCart(cart));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update your bag.");
    }
  }

  return (
    <Layout>
      <section className="cart-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><span>Your shopping bag</span></div>
        <div className="cart-heading"><div><span className="section-kicker">A FEW GOOD THINGS</span><h1>Your shopping bag</h1></div><span>{displayItems.length} {displayItems.length === 1 ? "item" : "items"}</span></div>
        {error && <div className="form-error" role="alert">{error}</div>}
        {loading ? <LoadingState label="Opening your saved bag..." /> : displayItems.length === 0 ? (
          <div className="cart-empty"><div className="empty-bag-icon"><ShoppingBag size={30} /></div><h2>Your bag is taking a little break.</h2><p>Find something useful, lovely, or just right for you.</p><Link className="button button-dark" to="/products">Explore the collection <ArrowRight size={16} /></Link></div>
        ) : (
          <div className="cart-layout">
            <div className="cart-items">
              {displayItems.map((item) => {
                return (
                  <article className="cart-line" key={item.key}>
                    <Link to={`/products/${item.slug}`} className="cart-line-image"><img src={item.imageUrl} alt={item.name} /></Link>
                    <div className="cart-line-info"><span>{item.brand}</span><Link to={`/products/${item.slug}`}><strong>{item.name}</strong></Link>{(item.size || item.color) && <small>{[item.size, item.color].filter(Boolean).join(" · ")}</small>}<span className="cart-stock">{item.availableStock} available</span></div>
                    <div className="cart-line-controls">
                      <strong>{inr.format(item.unitPrice * item.quantity)}</strong>
                      <div className="quantity-control">
                        <button type="button" aria-label="Decrease quantity" onClick={() => item.itemId !== null
                          ? void changeServerQuantity(item.itemId, item.quantity - 1)
                          : dispatch(setCartQuantity({ lineKey: item.key, quantity: item.quantity - 1 }))}><Minus size={13} /></button>
                        <span>{item.quantity}</span>
                        <button type="button" aria-label="Increase quantity" disabled={item.quantity >= item.availableStock} onClick={() => item.itemId !== null
                          ? void changeServerQuantity(item.itemId, item.quantity + 1)
                          : dispatch(setCartQuantity({ lineKey: item.key, quantity: item.quantity + 1 }))}><Plus size={13} /></button>
                      </div>
                      <button className="remove-line" type="button" onClick={() => item.itemId !== null
                        ? void changeServerQuantity(item.itemId, 0)
                        : dispatch(removeFromCart(item.key))}><Trash2 size={14} /> Remove</button>
                    </div>
                  </article>
                );
              })}
              <Link className="continue-shopping" to="/products">← Keep exploring</Link>
            </div>
            <aside className="order-summary">
              <span className="section-kicker">YOUR ORDER, AT A GLANCE</span><h2>Order summary</h2>
              <div className="summary-row"><span>Subtotal</span><strong>{inr.format(subtotal)}</strong></div>
              {discount > 0 && <div className="summary-row"><span>Coupon · {serverCart?.couponCode}</span><strong>−{inr.format(discount)}</strong></div>}
              <div className="summary-row"><span>Delivery</span><strong>{shipping === 0 ? "Complimentary" : inr.format(shipping)}</strong></div>
              <div className="summary-row"><span>Estimated tax</span><strong>{inr.format(tax)}</strong></div>
              <div className="summary-total"><span>Estimated total</span><strong>{inr.format(total)}</strong></div>
              {user && <form className="coupon-form" onSubmit={refreshWithCoupon}>
                <label htmlFor="coupon-code">Have a coupon?</label>
                <div><input id="coupon-code" value={coupon} onChange={(event) => setCoupon(event.target.value)} placeholder="Enter code" maxLength={40} /><button type="submit">Apply</button></div>
              </form>}
              {user
                ? <Link className="button button-dark checkout-button" to={serverCart?.couponCode ? `/checkout?coupon=${encodeURIComponent(serverCart.couponCode)}` : "/checkout"}>Continue to checkout <ArrowRight size={16} /></Link>
                : <Link className="button button-dark checkout-button" to="/login">Sign in to checkout <ArrowRight size={16} /></Link>}
              <div className="secure-note"><Check size={15} /> No real payment details are collected</div>
            </aside>
          </div>
        )}
      </section>
    </Layout>
  );
}

function CheckoutPage() {
  const dispatch = useShopDispatch();
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const urlCouponCode = searchParams.get("coupon");
  const user = useSelector((state: RootState) => state.auth.user);
  const cart = useSelector((state: RootState) => state.cart.serverCart);
  const [addresses, setAddresses] = useState<import("./types").Address[]>([]);
  const [selectedAddress, setSelectedAddress] = useState("");
  const [addressForm, setAddressForm] = useState<AddressInput>({
    label: "Home",
    recipientName: user?.fullName ?? "",
    phone: user?.phone ?? "",
    line1: "",
    line2: "",
    city: "",
    state: "",
    postalCode: "",
    country: "India",
    defaultAddress: true,
  });
  const [paymentMethod, setPaymentMethod] = useState("COD");
  const [coupon, setCoupon] = useState(urlCouponCode ?? "");
  const [appliedCoupon, setAppliedCoupon] = useState<string | null>(urlCouponCode);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user) return;
    let active = true;
    Promise.all([shopnestApi.getCart(urlCouponCode ?? undefined), shopnestApi.getAddresses()])
      .then(([savedCart, savedAddresses]) => {
        if (!active) return;
        dispatch(setServerCart(savedCart));
        setAppliedCoupon(savedCart.couponCode);
        setAddresses(savedAddresses);
        const defaultAddress = savedAddresses.find((address) => address.defaultAddress) ?? savedAddresses[0];
        if (defaultAddress) setSelectedAddress(String(defaultAddress.id));
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : "Could not prepare checkout.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [dispatch, urlCouponCode, user?.id]);

  if (!user) return <Navigate to="/login" replace />;

  async function saveAddress(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const saved = await shopnestApi.addAddress(addressForm);
      setAddresses((current) => addressForm.defaultAddress
        ? [...current.map((address) => ({ ...address, defaultAddress: false })), saved]
        : [...current, saved]);
      setSelectedAddress(String(saved.id));
      setAddressForm((current) => ({ ...current, line1: "", line2: "", city: "", state: "", postalCode: "" }));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save this address.");
    }
  }

  async function applyCoupon(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const updatedCart = await shopnestApi.getCart(coupon.trim());
      dispatch(setServerCart(updatedCart));
      setAppliedCoupon(updatedCart.couponCode);
      if (updatedCart.couponCode) setSearchParams({ coupon: updatedCart.couponCode });
      else setSearchParams({});
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not apply this coupon.");
    }
  }

  async function submitOrder() {
    if (!selectedAddress) {
      setError("Add or select a delivery address to continue.");
      return;
    }
    setBusy(true);
    setError("");
    try {
      const order = await shopnestApi.placeOrder(
        Number(selectedAddress),
        paymentMethod,
        appliedCoupon);
      dispatch(setServerCart(await shopnestApi.getCart()));
      navigate(`/orders/${encodeURIComponent(order.orderNumber)}`, { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "We could not place this order.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Layout>
      <section className="checkout-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><Link to="/cart">Your bag</Link><span>/</span><span>Checkout</span></div>
        <div className="checkout-heading"><span className="section-kicker">A SIMPLE, SECURE FINISH</span><h1>Make it yours.</h1><p>Demo payments are simulated; no real card details are requested or stored.</p></div>
        {error && <div className="form-error" role="alert">{error}</div>}
        {loading ? <LoadingState label="Preparing secure checkout..." /> : !cart || cart.items.length === 0 ? (
          <div className="cart-empty"><h2>Your bag is empty.</h2><p>Add something before heading to checkout.</p><Link className="button button-dark" to="/products">Explore products <ArrowRight size={16} /></Link></div>
        ) : (
          <div className="checkout-layout">
            <div className="checkout-main">
              <section className="checkout-card">
                <div className="checkout-card-heading"><span>01</span><div><h2>Delivery address</h2><p>Where should we send your order?</p></div></div>
                {addresses.length > 0 && (
                  <div className="address-options">
                    {addresses.map((address) => (
                      <label className={`address-option ${selectedAddress === String(address.id) ? "selected" : ""}`} key={address.id}>
                        <input type="radio" name="address" value={address.id} checked={selectedAddress === String(address.id)} onChange={(event) => setSelectedAddress(event.target.value)} />
                        <span><strong>{address.label} · {address.recipientName}</strong><small>{address.line1}{address.line2 ? `, ${address.line2}` : ""}, {address.city}, {address.state} {address.postalCode}</small><small>{address.phone}</small></span>
                      </label>
                    ))}
                  </div>
                )}
                <details className="address-form-details" open={addresses.length === 0}>
                  <summary>{addresses.length ? "Add another delivery address" : "Add a delivery address"}</summary>
                  <form className="address-form" onSubmit={saveAddress}>
                  <div className="address-form-grid">
                    <label>Address label<input required maxLength={40} value={addressForm.label} onChange={(event) => setAddressForm({ ...addressForm, label: event.target.value })} /></label>
                    <label>Recipient name<input required maxLength={160} autoComplete="name" value={addressForm.recipientName} onChange={(event) => setAddressForm({ ...addressForm, recipientName: event.target.value })} /></label>
                    <label>Phone<input required maxLength={30} autoComplete="tel" value={addressForm.phone} onChange={(event) => setAddressForm({ ...addressForm, phone: event.target.value })} /></label>
                    <label className="address-wide">Address line 1<input required maxLength={255} autoComplete="address-line1" value={addressForm.line1} onChange={(event) => setAddressForm({ ...addressForm, line1: event.target.value })} /></label>
                    <label className="address-wide">Address line 2 <span className="optional-label">optional</span><input maxLength={255} autoComplete="address-line2" value={addressForm.line2} onChange={(event) => setAddressForm({ ...addressForm, line2: event.target.value })} /></label>
                    <label>City<input required maxLength={100} autoComplete="address-level2" value={addressForm.city} onChange={(event) => setAddressForm({ ...addressForm, city: event.target.value })} /></label>
                    <label>State<input required maxLength={100} autoComplete="address-level1" value={addressForm.state} onChange={(event) => setAddressForm({ ...addressForm, state: event.target.value })} /></label>
                    <label>Postal code<input required maxLength={20} autoComplete="postal-code" value={addressForm.postalCode} onChange={(event) => setAddressForm({ ...addressForm, postalCode: event.target.value })} /></label>
                    <label>Country<input required maxLength={80} autoComplete="country-name" value={addressForm.country} onChange={(event) => setAddressForm({ ...addressForm, country: event.target.value })} /></label>
                  </div>
                  <label className="availability-filter"><input type="checkbox" checked={addressForm.defaultAddress} onChange={(event) => setAddressForm({ ...addressForm, defaultAddress: event.target.checked })} /><span>Make this my default address</span></label>
                  <button className="button button-secondary" type="submit">Save address</button>
                  </form>
                </details>
              </section>
              <section className="checkout-card">
                <div className="checkout-card-heading"><span>02</span><div><h2>Payment method</h2><p>Choose a clearly labelled demo option.</p></div></div>
                <div className="payment-options">
                  {[
                    ["COD", "Cash on delivery"],
                    ["UPI_DEMO", "UPI · demo simulation"],
                    ["CARD_DEMO", "Credit / debit card · demo simulation"],
                    ["NET_BANKING_DEMO", "Net banking · demo simulation"],
                  ].map(([value, label]) => (
                    <label className={`payment-option ${paymentMethod === value ? "selected" : ""}`} key={value}>
                      <input type="radio" name="payment" value={value} checked={paymentMethod === value} onChange={(event) => setPaymentMethod(event.target.value)} />
                      <span>{label}</span>
                    </label>
                  ))}
                </div>
                <p className="secure-note"><Check size={15} /> Never enter real card credentials in this demo.</p>
              </section>
            </div>
            <aside className="order-summary checkout-summary">
              <span className="section-kicker">READY WHEN YOU ARE</span><h2>Order summary</h2>
              <div className="checkout-products">{cart.items.map((item) => <div key={item.itemId}><span>{item.productName} × {item.quantity}</span><strong>{inr.format(item.unitPrice * item.quantity)}</strong></div>)}</div>
              <form className="coupon-form" onSubmit={applyCoupon}>
                <label htmlFor="checkout-coupon">Discount code</label>
                <div><input id="checkout-coupon" value={coupon} onChange={(event) => setCoupon(event.target.value)} placeholder="Enter code" maxLength={40} /><button type="submit">Apply</button></div>
              </form>
              <div className="summary-row"><span>Subtotal</span><strong>{inr.format(cart.subtotal)}</strong></div>
              {cart.discount > 0 && <div className="summary-row"><span>Discount · {cart.couponCode}</span><strong>−{inr.format(cart.discount)}</strong></div>}
              <div className="summary-row"><span>Delivery</span><strong>{cart.shipping === 0 ? "Complimentary" : inr.format(cart.shipping)}</strong></div>
              <div className="summary-row"><span>Estimated tax</span><strong>{inr.format(cart.tax)}</strong></div>
              <div className="summary-total"><span>Total payable</span><strong>{inr.format(cart.total)}</strong></div>
              <button className="button button-dark checkout-button" type="button" onClick={() => void submitOrder()} disabled={busy || !selectedAddress}>{busy ? "Placing your order..." : "Place demo order"} <ArrowRight size={16} /></button>
              {appliedCoupon && <small className="applied-coupon">Coupon {appliedCoupon} applied</small>}
            </aside>
          </div>
        )}
      </section>
    </Layout>
  );
}

function AuthPage({ register = false }: { register?: boolean }) {
  const dispatch = useShopDispatch();
  const navigate = useNavigate();
  const user = useSelector((state: RootState) => state.auth.user);
  const localCart = useSelector((state: RootState) => state.cart.items);
  const localWishlist = useSelector((state: RootState) => state.wishlist.products);
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [phone, setPhone] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  if (user) return <Navigate to="/account" replace />;

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const session = register
        ? await shopnestApi.register(fullName, email, password, phone)
        : await shopnestApi.login(email, password);
      dispatch(setSession(session));
      if (localCart.length > 0) {
        try {
          let cart = await shopnestApi.getCart();
          for (const line of localCart) {
            const existing = cart.items.find((item) =>
              item.productId === line.product.id
              && item.size === (line.size ?? null)
              && item.color === (line.color ?? null));
            let remaining = Math.max(0, line.quantity - (existing?.quantity ?? 0));
            while (remaining > 0) {
              const batch = Math.min(remaining, 20);
              cart = await shopnestApi.addCartItem(
                line.product.id,
                line.size,
                line.color,
                batch);
              remaining -= batch;
            }
          }
          dispatch(setServerCart(cart));
          dispatch(clearCart());
        } catch (syncError) {
          window.alert(syncError instanceof Error
            ? `You are signed in, but your saved bag could not be fully synced: ${syncError.message}`
            : "You are signed in, but your saved bag could not be fully synced.");
        }
      }
      if (localWishlist.length > 0) {
        try {
          let savedProducts = await shopnestApi.getWishlist();
          for (const product of localWishlist) {
            if (!savedProducts.some((saved) => saved.id === product.id)) {
              savedProducts = await shopnestApi.addWishlistProduct(product.id);
            }
          }
          dispatch(setServerWishlist(savedProducts));
          dispatch(clearWishlist());
        } catch (syncError) {
          window.alert(syncError instanceof Error
            ? `You are signed in, but your saved wishlist could not be fully synced: ${syncError.message}`
            : "You are signed in, but your saved wishlist could not be fully synced.");
        }
      }
      navigate("/account", { replace: true });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "We couldn't complete sign-in.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Layout>
      <section className="auth-page">
        <div className="auth-card">
          <span className="section-kicker">{register ? "A GOOD PLACE TO BEGIN" : "WELCOME BACK"}</span>
          <h1>{register ? "Create your account." : "Come on in."}</h1>
          <p>{register ? "Save the things you love and keep your orders in one place." : "Sign in to your SHOPNEST account."}</p>
          {error && <div className="form-error" role="alert">{error}</div>}
          <form onSubmit={submit}>
            {register && <label>Full name<input autoComplete="name" maxLength={160} required value={fullName} onChange={(event) => setFullName(event.target.value)} /></label>}
            <label>Email address<input autoComplete="email" type="email" maxLength={190} required value={email} onChange={(event) => setEmail(event.target.value)} /></label>
            <label>Password<input autoComplete={register ? "new-password" : "current-password"} type="password" minLength={8} maxLength={72} required value={password} onChange={(event) => setPassword(event.target.value)} /></label>
            {register && <label>Phone <span className="optional-label">optional</span><input autoComplete="tel" maxLength={30} value={phone} onChange={(event) => setPhone(event.target.value)} /></label>}
            <button className="button button-dark auth-submit" type="submit" disabled={busy}>{busy ? "One moment..." : register ? "Create account" : "Sign in"} <ArrowRight size={15} /></button>
          </form>
          {!register && <div className="demo-credentials"><strong>Demo accounts</strong><span>Customer: customer@shopnest.com / Customer@123</span><span>Admin: admin@shopnest.com / Admin@123</span></div>}
          <p className="auth-switch">{register ? "Already have an account?" : "New to SHOPNEST?"} <Link to={register ? "/login" : "/register"}>{register ? "Sign in" : "Create an account"}</Link></p>
        </div>
      </section>
    </Layout>
  );
}

function AccountPage() {
  const dispatch = useShopDispatch();
  const user = useSelector((state: RootState) => state.auth.user);
  const [error, setError] = useState("");
  const [addresses, setAddresses] = useState<Address[]>([]);
  const [orders, setOrders] = useState<Order[]>([]);
  const [passwordForm, setPasswordForm] = useState({ current: "", next: "", confirm: "" });
  const [passwordNotice, setPasswordNotice] = useState("");
  const [passwordBusy, setPasswordBusy] = useState(false);
  const [addressEditorOpen, setAddressEditorOpen] = useState(false);
  const [editingAddressId, setEditingAddressId] = useState<number | null>(null);
  const [addressForm, setAddressForm] = useState<AddressInput>({
    label: "Home",
    recipientName: user?.fullName ?? "",
    phone: user?.phone ?? "",
    line1: "",
    line2: "",
    city: "",
    state: "",
    postalCode: "",
    country: "India",
    defaultAddress: false,
  });

  useEffect(() => {
    if (!user) return;
    Promise.all([shopnestApi.getProfile(), shopnestApi.getAddresses(), shopnestApi.getOrders()])
      .then(([profile, savedAddresses, savedOrders]) => {
        dispatch(updateUser(profile));
        setAddresses(savedAddresses);
        setOrders(savedOrders);
      })
      .catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load your account."));
  }, [dispatch, user?.id]);

  if (!user) return <Navigate to="/login" replace />;
  const currentUser = user;

  function signOut() {
    dispatch(clearSession());
  }

  async function cancelOrder(orderNumber: string) {
    setError("");
    try {
      const cancelled = await shopnestApi.cancelOrder(orderNumber);
      setOrders((current) => current.map((order) => order.orderNumber === orderNumber ? cancelled : order));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not cancel this order.");
    }
  }

  async function changePassword(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setPasswordNotice("");
    if (passwordForm.next !== passwordForm.confirm) {
      setError("The new password and confirmation do not match.");
      return;
    }
    setPasswordBusy(true);
    try {
      await shopnestApi.changePassword(passwordForm.current, passwordForm.next);
      setPasswordForm({ current: "", next: "", confirm: "" });
      setPasswordNotice("Your password has been updated.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not change your password.");
    } finally {
      setPasswordBusy(false);
    }
  }

  async function saveAccountAddress(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      if (editingAddressId !== null) {
        const updated = await shopnestApi.updateAddress(editingAddressId, addressForm);
        setAddresses((current) => current.map((address) => address.id === updated.id
          ? updated
          : addressForm.defaultAddress ? { ...address, defaultAddress: false } : address));
      } else {
        const created = await shopnestApi.addAddress(addressForm);
        setAddresses((current) => addressForm.defaultAddress
          ? [...current.map((address) => ({ ...address, defaultAddress: false })), created]
          : [...current, created]);
      }
      setAddressEditorOpen(false);
      setEditingAddressId(null);
      setAddressForm({
        label: "Home", recipientName: currentUser.fullName, phone: currentUser.phone ?? "", line1: "",
        line2: "", city: "", state: "", postalCode: "", country: "India", defaultAddress: false,
      });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save this address.");
    }
  }

  async function removeAccountAddress(address: Address) {
    if (!window.confirm(`Remove the ${address.label.toLowerCase()} address?`)) return;
    try {
      setAddresses(await shopnestApi.deleteAddress(address.id));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not remove this address.");
    }
  }

  return (
    <Layout>
      <section className="account-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><span>Your account</span></div>
        <div className="account-card">
          <div className="account-avatar">{user.fullName.charAt(0).toUpperCase()}</div>
          <span className="section-kicker">YOUR SHOPNEST ACCOUNT</span>
          <h1>Hello, {user.fullName.split(" ")[0]}.</h1>
          <p>{user.email}</p>
          {user.phone && <p>{user.phone}</p>}
          <div className="account-roles">{user.roles.map((role) => <span key={role}>{role}</span>)}</div>
          {error && <div className="form-error" role="alert">{error}</div>}
          <div className="account-actions"><Link className="button button-dark" to="/cart">Your shopping bag <ShoppingBag size={16} /></Link><Link className="button button-secondary" to="/checkout">Delivery addresses</Link><button className="button button-secondary" type="button" onClick={signOut}>Sign out</button></div>
        </div>
        <section className="account-section">
          <div className="section-heading"><div><span className="section-kicker">DELIVERED WITH CARE</span><h2>Your saved addresses</h2></div><button className="button button-secondary" type="button" onClick={() => { setEditingAddressId(null); setAddressForm({ label: "Home", recipientName: user.fullName, phone: user.phone ?? "", line1: "", line2: "", city: "", state: "", postalCode: "", country: "India", defaultAddress: false }); setAddressEditorOpen(!addressEditorOpen); }}>Add address</button></div>
          {addresses.length === 0 ? <p className="account-note">You have not saved an address yet. Add one during checkout.</p> : (
            <div className="address-list">{addresses.map((address) => (
              <article className="saved-address" key={address.id}>
                <strong>{address.label} · {address.recipientName}{address.defaultAddress ? <span className="default-address-tag">DEFAULT</span> : null}</strong>
                <span>{address.line1}{address.line2 ? `, ${address.line2}` : ""}, {address.city}, {address.state} {address.postalCode}, {address.country}</span>
                <small>{address.phone}</small>
                <div className="table-actions"><button type="button" onClick={() => { setEditingAddressId(address.id); setAddressForm({ label: address.label, recipientName: address.recipientName, phone: address.phone, line1: address.line1, line2: address.line2 ?? "", city: address.city, state: address.state, postalCode: address.postalCode, country: address.country, defaultAddress: address.defaultAddress }); setAddressEditorOpen(true); }}>Edit</button><button className="danger-action" type="button" onClick={() => void removeAccountAddress(address)}>Remove</button></div>
              </article>
            ))}</div>
          )}
          {addressEditorOpen && <form className="address-management-form" onSubmit={saveAccountAddress}>
            <h3>{editingAddressId ? "Edit address" : "Add address"}</h3>
            <div className="address-form-grid">
              <label>Label<input required maxLength={40} value={addressForm.label} onChange={(event) => setAddressForm({ ...addressForm, label: event.target.value })} /></label>
              <label>Recipient<input required maxLength={160} value={addressForm.recipientName} onChange={(event) => setAddressForm({ ...addressForm, recipientName: event.target.value })} /></label>
              <label>Phone<input required maxLength={30} value={addressForm.phone} onChange={(event) => setAddressForm({ ...addressForm, phone: event.target.value })} /></label>
              <label>Address line 1<input required maxLength={255} value={addressForm.line1} onChange={(event) => setAddressForm({ ...addressForm, line1: event.target.value })} /></label>
              <label>Address line 2<input maxLength={255} value={addressForm.line2} onChange={(event) => setAddressForm({ ...addressForm, line2: event.target.value })} /></label>
              <label>City<input required maxLength={100} value={addressForm.city} onChange={(event) => setAddressForm({ ...addressForm, city: event.target.value })} /></label>
              <label>State<input required maxLength={100} value={addressForm.state} onChange={(event) => setAddressForm({ ...addressForm, state: event.target.value })} /></label>
              <label>Postal code<input required maxLength={20} value={addressForm.postalCode} onChange={(event) => setAddressForm({ ...addressForm, postalCode: event.target.value })} /></label>
              <label>Country<input required maxLength={80} value={addressForm.country} onChange={(event) => setAddressForm({ ...addressForm, country: event.target.value })} /></label>
            </div>
            <label className="availability-filter"><input type="checkbox" checked={addressForm.defaultAddress} onChange={(event) => setAddressForm({ ...addressForm, defaultAddress: event.target.checked })} /><span>Make this my default address</span></label>
            <button className="button button-dark" type="submit">{editingAddressId ? "Save address" : "Add address"}</button>
          </form>}
        </section>
        <section className="account-section">
          <div className="section-heading"><div><span className="section-kicker">THE GOOD THINGS YOU ORDERED</span><h2>Order history</h2></div></div>
          {orders.length === 0 ? <p className="account-note">Your orders will appear here after checkout.</p> : (
            <div className="order-list">{orders.map((order) => (
              <article className="order-row" key={order.orderNumber}>
                <div><strong>{order.orderNumber}</strong><span>{order.itemCount} items · {order.status}</span></div>
                <strong>{inr.format(order.total)}</strong>
                <div className="order-row-actions">
                  <Link className="text-link" to={`/orders/${encodeURIComponent(order.orderNumber)}`}>View order <ArrowRight size={14} /></Link>
                  {["PENDING", "PLACED", "PROCESSING"].includes(order.status) && <button className="filter-reset" type="button" onClick={() => void cancelOrder(order.orderNumber)}>Cancel order</button>}
                </div>
              </article>
            ))}</div>
          )}
        </section>
        <section className="account-section">
          <div className="section-heading"><div><span className="section-kicker">KEEP YOUR ACCOUNT YOURS</span><h2>Change password</h2></div></div>
          {passwordNotice && <p className="admin-notice" role="status">{passwordNotice}</p>}
          <form className="password-change" onSubmit={changePassword}>
            <label>Current password<input required type="password" autoComplete="current-password" maxLength={72} value={passwordForm.current} onChange={(event) => setPasswordForm({ ...passwordForm, current: event.target.value })} /></label>
            <label>New password<input required type="password" autoComplete="new-password" minLength={8} maxLength={72} value={passwordForm.next} onChange={(event) => setPasswordForm({ ...passwordForm, next: event.target.value })} /></label>
            <label>Confirm new password<input required type="password" autoComplete="new-password" minLength={8} maxLength={72} value={passwordForm.confirm} onChange={(event) => setPasswordForm({ ...passwordForm, confirm: event.target.value })} /></label>
            <button className="button button-secondary" type="submit" disabled={passwordBusy}>{passwordBusy ? "Saving..." : "Update password"}</button>
          </form>
        </section>
      </section>
    </Layout>
  );
}

function OrderPage() {
  const { orderNumber = "" } = useParams();
  const [order, setOrder] = useState<Order | null>(null);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    shopnestApi.getOrder(orderNumber)
      .then((result) => { if (active) setOrder(result); })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Could not load this order."); });
    return () => { active = false; };
  }, [orderNumber]);

  if (error) return <Layout><ErrorState message={error} /></Layout>;
  if (!order) return <Layout><LoadingState label="Finding your order..." /></Layout>;

  return (
    <Layout>
      <section className="order-confirmation">
        <div className="order-confirmation-mark"><Check size={28} /></div>
        <span className="section-kicker">ORDER RECEIVED</span>
        <h1>Thank you. Good things are on their way.</h1>
        <p>Your order <strong>{order.orderNumber}</strong> is {order.status.toLowerCase()}. Payment in this demo is simulated.</p>
        <div className="order-confirmation-summary">
          <div><span>Items</span><strong>{order.itemCount}</strong></div>
          <div><span>Order status</span><strong>{order.status}</strong></div>
          <div><span>Order total</span><strong>{inr.format(order.total)}</strong></div>
        </div>
        <div className="account-actions"><Link className="button button-dark" to="/account">See your orders <ArrowRight size={16} /></Link><Link className="button button-secondary" to="/products">Keep exploring</Link></div>
      </section>
    </Layout>
  );
}

function AdminPage() {
  const user = useSelector((state: RootState) => state.auth.user);
  const isStaff = user?.roles.some((role) => role === "ADMIN" || role === "STAFF") ?? false;
  const [section, setSection] = useState("overview");
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [products, setProducts] = useState<AdminProduct[]>([]);
  const [categories, setCategories] = useState<AdminCategory[]>([]);
  const [brands, setBrands] = useState<AdminBrand[]>([]);
  const [orders, setOrders] = useState<AdminOrder[]>([]);
  const [customers, setCustomers] = useState<AdminCustomer[]>([]);
  const [coupons, setCoupons] = useState<AdminCoupon[]>([]);
  const [banners, setBanners] = useState<AdminBanner[]>([]);
  const [query, setQuery] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  const [editingProduct, setEditingProduct] = useState<number | null>(null);
  const [editingCategory, setEditingCategory] = useState<number | null>(null);
  const [categoryForm, setCategoryForm] = useState<AdminCategoryInput>({
    name: "",
    description: "",
    imageUrl: "",
    active: true,
  });
  const [editingBrand, setEditingBrand] = useState<number | null>(null);
  const [brandForm, setBrandForm] = useState<AdminBrandInput>({ name: "", logoUrl: "" });
  const [stockDrafts, setStockDrafts] = useState<Record<number, string>>({});
  const [sizeInput, setSizeInput] = useState("");
  const [colorInput, setColorInput] = useState("Midnight, Ivory, Sage");
  const [specificationInput, setSpecificationInput] = useState('{"Material":"Everyday quality","Warranty":"1 year limited warranty"}');
  const emptyProduct = (): AdminProductInput => ({
    name: "",
    description: "",
    sku: "",
    brandId: brands[0]?.id ?? 0,
    categoryId: categories[0]?.id ?? 0,
    imageUrl: "",
    price: 0,
    discountPrice: null,
    stockQuantity: 0,
    sizes: [],
    colors: ["Midnight", "Ivory", "Sage"],
    specifications: {},
    featured: false,
    bestSeller: false,
  });
  const [productForm, setProductForm] = useState<AdminProductInput>(emptyProduct());
  const [couponForm, setCouponForm] = useState({
    code: "",
    description: "",
    discountType: "PERCENT",
    discountValue: 10,
    minimumOrder: 0,
    usageLimit: 100,
    startsAt: new Date().toISOString().slice(0, 16),
    expiresAt: new Date(Date.now() + 30 * 86400000).toISOString().slice(0, 16),
  });
  const [bannerForm, setBannerForm] = useState({
    title: "",
    subtitle: "",
    imageUrl: "",
    linkUrl: "/products",
    position: "HOME_HERO",
    startsAt: new Date().toISOString().slice(0, 16),
    expiresAt: new Date(Date.now() + 90 * 86400000).toISOString().slice(0, 16),
  });

  useEffect(() => {
    if (!isStaff) return;
    let active = true;
    setError("");
    Promise.all([
      shopnestApi.getAdminDashboard(),
      shopnestApi.getAdminProducts(),
      shopnestApi.getAdminCategories(),
      shopnestApi.getAdminBrands(),
      shopnestApi.getAdminOrders(),
      shopnestApi.getAdminCustomers(),
      shopnestApi.getAdminCoupons(),
      shopnestApi.getAdminBanners(),
    ])
      .then(([summary, productPage, categoryList, brandList, orderList, customerList, couponList, bannerList]) => {
        if (!active) return;
        setDashboard(summary);
        setProducts(productPage.content);
        setCategories(categoryList);
        setBrands(brandList);
        setOrders(orderList);
        setCustomers(customerList);
        setCoupons(couponList);
        setBanners(bannerList);
        setProductForm((current) => current.brandId ? current : {
          ...current,
          brandId: brandList[0]?.id ?? 0,
          categoryId: categoryList[0]?.id ?? 0,
        });
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : "Could not load the admin workspace.");
      });
    return () => { active = false; };
  }, [isStaff]);

  if (!user) return <Navigate to="/login" replace />;
  if (!isStaff) return <Layout><ErrorState message="This workspace is only available to SHOPNEST staff." /></Layout>;

  async function reloadProducts(search = query) {
    const result = await shopnestApi.getAdminProducts(search);
    setProducts(result.content);
  }

  async function reloadOrders() {
    setOrders(await shopnestApi.getAdminOrders());
  }

  async function saveProduct(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setNotice("");
    try {
      let specifications: Record<string, string>;
      try {
        const parsed: unknown = JSON.parse(specificationInput);
        if (!parsed || typeof parsed !== "object" || Array.isArray(parsed)
          || Object.values(parsed).some((value) => typeof value !== "string")) {
          throw new Error("Specifications must be a JSON object with text values.");
        }
        specifications = parsed as Record<string, string>;
      } catch (parseError) {
        throw new Error(parseError instanceof Error ? parseError.message : "Specifications must be valid JSON.");
      }
      const payload = {
        ...productForm,
        sizes: sizeInput.split(",").map((value) => value.trim()).filter(Boolean),
        colors: colorInput.split(",").map((value) => value.trim()).filter(Boolean),
        specifications,
      };
      if (editingProduct) await shopnestApi.updateAdminProduct(editingProduct, payload);
      else await shopnestApi.createAdminProduct(payload);
      await reloadProducts();
      setProductForm(emptyProduct());
      setSizeInput("");
      setColorInput("Midnight, Ivory, Sage");
      setSpecificationInput('{"Material":"Everyday quality","Warranty":"1 year limited warranty"}');
      setEditingProduct(null);
      setNotice(editingProduct ? "Product details saved." : "Product added to the catalog.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save the product.");
    } finally {
      setBusy(false);
    }
  }

  function editProduct(product: AdminProduct) {
    setEditingProduct(product.id);
    setProductForm({
      name: product.name,
      description: product.description,
      sku: product.sku,
      brandId: brands.find((brand) => brand.name === product.brand)?.id ?? brands[0]?.id ?? 0,
      categoryId: categories.find((category) => category.name === product.category)?.id ?? categories[0]?.id ?? 0,
      imageUrl: product.imageUrl,
      price: product.price,
      discountPrice: product.discountPrice,
      stockQuantity: product.stockQuantity,
      sizes: [],
      colors: [],
      specifications: {},
      featured: product.featured,
      bestSeller: product.bestSeller,
    });
    setSizeInput("");
    setColorInput("");
    setSpecificationInput("{}");
    setSection("products");
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  async function saveStock(product: AdminProduct) {
    const quantity = Number(stockDrafts[product.id] ?? product.stockQuantity);
    setError("");
    try {
      await shopnestApi.updateAdminStock(product.id, quantity);
      setStockDrafts((current) => ({ ...current, [product.id]: String(quantity) }));
      await reloadProducts();
      setNotice(`${product.name} inventory updated.`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update inventory.");
    }
  }

  async function uploadProductImage(event: React.ChangeEvent<HTMLInputElement>) {
    const fileInput = event.currentTarget;
    const image = fileInput.files?.[0];
    if (!image) return;
    setError("");
    try {
      const uploaded = await shopnestApi.uploadAdminImage(image);
      setProductForm((current) => ({ ...current, imageUrl: uploaded.imageUrl }));
      setNotice("Product image uploaded.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not upload this image.");
    } finally {
      fileInput.value = "";
    }
  }

  async function deactivateProduct(product: AdminProduct) {
    if (!window.confirm(`Remove ${product.name} from the customer catalog?`)) return;
    try {
      await shopnestApi.deactivateAdminProduct(product.id);
      await reloadProducts();
      setNotice("Product was removed from the active catalog.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not remove this product.");
    }
  }

  async function changeOrderStatus(order: AdminOrder, status: string) {
    try {
      await shopnestApi.updateAdminOrder(order.orderNumber, status);
      await reloadOrders();
      setNotice(`${order.orderNumber} moved to ${status.toLowerCase()}.`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update order status.");
    }
  }

  async function changeCustomerStatus(customer: AdminCustomer) {
    const status = customer.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    try {
      const updated = await shopnestApi.updateAdminCustomer(customer.id, status);
      setCustomers((current) => current.map((item) => item.id === updated.id ? updated : item));
      setNotice(`${customer.fullName}'s account is now ${status.toLowerCase()}.`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update this customer.");
    }
  }

  async function createCoupon(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      const created = await shopnestApi.createAdminCoupon({
        ...couponForm,
        startsAt: `${couponForm.startsAt}:00`,
        expiresAt: `${couponForm.expiresAt}:00`,
      });
      setCoupons((current) => [created, ...current]);
      setCouponForm((current) => ({ ...current, code: "", description: "" }));
      setNotice("Coupon created.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not create coupon.");
    }
  }

  async function createBanner(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    try {
      const created = await shopnestApi.createAdminBanner({
        ...bannerForm,
        startsAt: `${bannerForm.startsAt}:00`,
        expiresAt: `${bannerForm.expiresAt}:00`,
      });
      setBanners((current) => [created, ...current]);
      setBannerForm((current) => ({ ...current, title: "", subtitle: "", imageUrl: "" }));
      setNotice("Promotional banner created.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not create banner.");
    }
  }

  async function saveCategory(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const saved = editingCategory === null
        ? await shopnestApi.createAdminCategory(categoryForm)
        : await shopnestApi.updateAdminCategory(editingCategory, categoryForm);
      setCategories((current) => editingCategory === null
        ? [...current, saved].sort((left, right) => left.name.localeCompare(right.name))
        : current.map((category) => category.id === saved.id ? saved : category)
          .sort((left, right) => left.name.localeCompare(right.name)));
      setCategoryForm({ name: "", description: "", imageUrl: "", active: true });
      setEditingCategory(null);
      setNotice(editingCategory === null ? "Category created." : "Category updated.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save this category.");
    }
  }

  async function saveBrand(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    try {
      const saved = editingBrand === null
        ? await shopnestApi.createAdminBrand(brandForm)
        : await shopnestApi.updateAdminBrand(editingBrand, brandForm);
      setBrands((current) => editingBrand === null
        ? [...current, saved].sort((left, right) => left.name.localeCompare(right.name))
        : current.map((brand) => brand.id === saved.id ? saved : brand)
          .sort((left, right) => left.name.localeCompare(right.name)));
      setBrandForm({ name: "", logoUrl: "" });
      setEditingBrand(null);
      setNotice(editingBrand === null ? "Brand created." : "Brand updated.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not save this brand.");
    }
  }

  async function toggleCoupon(coupon: AdminCoupon) {
    try {
      const updated = await shopnestApi.setAdminCouponActive(coupon.id, !coupon.active);
      setCoupons((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update coupon.");
    }
  }

  async function toggleBanner(banner: AdminBanner) {
    try {
      const updated = await shopnestApi.setAdminBannerActive(banner.id, !banner.active);
      setBanners((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not update banner.");
    }
  }

  const navItems = [
    ["overview", "Overview"],
    ["products", "Products & inventory"],
    ["taxonomy", "Categories & brands"],
    ["orders", "Orders"],
    ["customers", "Customers"],
    ["marketing", "Marketing"],
  ];

  return (
    <Layout>
      <section className="admin-page">
        <div className="admin-heading"><div><span className="section-kicker">SHOPNEST OPERATIONS</span><h1>Admin workspace</h1></div><span className="admin-role">{user.roles.join(" · ")}</span></div>
        <nav className="admin-tabs" aria-label="Admin sections">
          {navItems.map(([key, label]) => <button className={section === key ? "active" : ""} type="button" key={key} onClick={() => setSection(key)}>{label}</button>)}
        </nav>
        {error && <div className="form-error" role="alert">{error}</div>}
        {notice && <p className="admin-notice" role="status">{notice}</p>}
        {section === "overview" && (
          dashboard ? (
            <>
              <div className="metric-grid">
                {[
                  ["Revenue", inr.format(dashboard.metrics.revenue)],
                  ["Orders", dashboard.metrics.totalOrders],
                  ["Customers", dashboard.metrics.customers],
                  ["Active products", dashboard.metrics.products],
                  ["Pending orders", dashboard.metrics.pendingOrders],
                  ["Delivered", dashboard.metrics.deliveredOrders],
                  ["Low stock", dashboard.metrics.lowStock],
                ].map(([label, value]) => <article className="metric-card" key={label}><span>{label}</span><strong>{value}</strong></article>)}
              </div>
              <div className="admin-panel">
                <div className="section-heading"><div><span className="section-kicker">RECENT PERFORMANCE</span><h2>Monthly revenue</h2></div></div>
                {dashboard.monthlyRevenue.length === 0 ? <p className="account-note">Monthly sales data will appear here as orders arrive.</p> : (
                  <div className="revenue-chart" role="img" aria-label="Monthly revenue bars">
                    {dashboard.monthlyRevenue.map((month) => {
                      const maxRevenue = Math.max(...dashboard.monthlyRevenue.map((entry) => Number(entry.revenue)), 1);
                      return <div className="revenue-column" key={month.month}><span>{inr.format(month.revenue)}</span><div style={{ height: `${Math.max(6, Number(month.revenue) / maxRevenue * 100)}%` }} /><small>{month.month}</small></div>;
                    })}
                  </div>
                )}
              </div>
              <div className="admin-panel">
                <div className="section-heading"><div><span className="section-kicker">LATEST ACTIVITY</span><h2>Recent orders</h2></div><button className="text-link" type="button" onClick={() => setSection("orders")}>All orders <ArrowRight size={14} /></button></div>
                <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Order</th><th>Customer</th><th>Status</th><th>Total</th></tr></thead><tbody>{dashboard.recentOrders.map((order) => <tr key={order.orderNumber}><td>{order.orderNumber}</td><td>{order.customerName}</td><td>{order.status}</td><td>{inr.format(order.total)}</td></tr>)}</tbody></table></div>
              </div>
            </>
          ) : <LoadingState label="Loading store performance..." />
        )}
        {section === "products" && (
          <div className="admin-products-layout">
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">{editingProduct ? "UPDATE CATALOG" : "GROW THE CATALOG"}</span><h2>{editingProduct ? "Edit product" : "Add a product"}</h2></div></div>
              <form className="admin-form" onSubmit={saveProduct}>
                <label>Product name<input required maxLength={180} value={productForm.name} onChange={(event) => setProductForm({ ...productForm, name: event.target.value })} /></label>
                <label>SKU<input required maxLength={80} value={productForm.sku} onChange={(event) => setProductForm({ ...productForm, sku: event.target.value })} /></label>
                <label>Category<select required value={productForm.categoryId || ""} onChange={(event) => setProductForm({ ...productForm, categoryId: Number(event.target.value) })}><option value="">Choose category</option>{categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
                <label>Brand<select required value={productForm.brandId || ""} onChange={(event) => setProductForm({ ...productForm, brandId: Number(event.target.value) })}><option value="">Choose brand</option>{brands.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label>
                <label>Price ₹<input required min="0.01" step="0.01" type="number" value={productForm.price || ""} onChange={(event) => setProductForm({ ...productForm, price: Number(event.target.value) })} /></label>
                <label>Discount price ₹<input min="0" step="0.01" type="number" value={productForm.discountPrice ?? ""} onChange={(event) => setProductForm({ ...productForm, discountPrice: event.target.value ? Number(event.target.value) : null })} /></label>
                {!editingProduct && <label>Opening stock<input required min="0" max="100000" type="number" value={productForm.stockQuantity} onChange={(event) => setProductForm({ ...productForm, stockQuantity: Number(event.target.value) })} /></label>}
                <label className="admin-form-wide">Product image URL<input required maxLength={1000} type="text" value={productForm.imageUrl} onChange={(event) => setProductForm({ ...productForm, imageUrl: event.target.value })} /></label>
                <label className="admin-form-wide">Or upload an image <span className="optional-label">JPEG, PNG, or WebP · 5 MB max</span><input type="file" accept="image/jpeg,image/png,image/webp" onChange={(event) => void uploadProductImage(event)} /></label>
                <label className="admin-form-wide">Description<textarea required rows={3} value={productForm.description} onChange={(event) => setProductForm({ ...productForm, description: event.target.value })} /></label>
                <label>Sizes <span className="optional-label">comma separated</span><input value={sizeInput} onChange={(event) => setSizeInput(event.target.value)} /></label>
                <label>Colours <span className="optional-label">comma separated</span><input value={colorInput} onChange={(event) => setColorInput(event.target.value)} /></label>
                <label className="admin-form-wide">Specifications JSON<textarea rows={3} value={specificationInput} onChange={(event) => setSpecificationInput(event.target.value)} /></label>
                <div className="admin-checkboxes"><label><input type="checkbox" checked={productForm.featured} onChange={(event) => setProductForm({ ...productForm, featured: event.target.checked })} /> Featured</label><label><input type="checkbox" checked={productForm.bestSeller} onChange={(event) => setProductForm({ ...productForm, bestSeller: event.target.checked })} /> Bestseller</label></div>
                {editingProduct && <p className="admin-help">Editing keeps the existing size and colour variants. Update stock in the inventory table below.</p>}
                <div className="admin-form-actions"><button className="button button-dark" type="submit" disabled={busy}>{busy ? "Saving..." : editingProduct ? "Save changes" : "Add product"} <Check size={15} /></button>{editingProduct && <button className="button button-secondary" type="button" onClick={() => { setEditingProduct(null); setProductForm(emptyProduct()); }}>Cancel edit</button>}</div>
              </form>
            </section>
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">CATALOG CONTROL</span><h2>Products & inventory</h2></div></div>
              <form className="admin-search" onSubmit={(event) => { event.preventDefault(); void reloadProducts(); }}><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search name, SKU, or brand" /><button className="button button-secondary" type="submit">Search</button></form>
              <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Product</th><th>Price</th><th>Stock</th><th>Actions</th></tr></thead><tbody>{products.map((product) => <tr key={product.id}>
                <td><strong>{product.name}</strong><small>{product.brand} · {product.sku} · {product.active ? product.category : "Inactive"}</small></td>
                <td>{inr.format(product.discountPrice ?? product.price)}</td>
                <td><div className="stock-editor"><input aria-label={`Stock for ${product.name}`} type="number" min="0" max="100000" value={stockDrafts[product.id] ?? product.stockQuantity} onChange={(event) => setStockDrafts({ ...stockDrafts, [product.id]: event.target.value })} /><button type="button" onClick={() => void saveStock(product)}>Save</button></div></td>
                <td><div className="table-actions"><button type="button" onClick={() => editProduct(product)}>Edit</button><button type="button" className="danger-action" onClick={() => void deactivateProduct(product)}>Remove</button></div></td>
              </tr>)}</tbody></table></div>
            </section>
          </div>
        )}
        {section === "orders" && (
          <section className="admin-panel">
            <div className="section-heading"><div><span className="section-kicker">FULFILMENT</span><h2>Order management</h2></div></div>
            <form className="admin-search" onSubmit={async (event) => { event.preventDefault(); try { setOrders(await shopnestApi.getAdminOrders(query)); } catch (reason) { setError(reason instanceof Error ? reason.message : "Could not search orders."); } }}><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search order number or customer" /><button className="button button-secondary" type="submit">Search</button></form>
            <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Status</th><th>Update</th></tr></thead><tbody>{orders.map((order) => <tr key={order.orderNumber}><td>{order.orderNumber}</td><td>{order.customerName}</td><td>{inr.format(order.total)}</td><td>{order.status}</td><td><select aria-label={`Status for ${order.orderNumber}`} value="" onChange={(event) => { if (event.target.value) void changeOrderStatus(order, event.target.value); }}><option value="">Choose next status</option>{(order.status === "PENDING" || order.status === "PLACED" ? ["PROCESSING", "CANCELLED"] : order.status === "PROCESSING" ? ["SHIPPED", "CANCELLED"] : order.status === "SHIPPED" ? ["DELIVERED"] : []).map((status) => <option key={status} value={status}>{status}</option>)}</select></td></tr>)}</tbody></table></div>
          </section>
        )}
        {section === "taxonomy" && (
          <div className="marketing-grid">
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">SHOP BY DEPARTMENT</span><h2>{editingCategory === null ? "Create category" : "Edit category"}</h2></div></div>
              <form className="admin-form" onSubmit={saveCategory}>
                <label>Category name<input required maxLength={100} value={categoryForm.name} onChange={(event) => setCategoryForm({ ...categoryForm, name: event.target.value })} /></label>
                <label>Category image URL<input required type="url" maxLength={1000} value={categoryForm.imageUrl} onChange={(event) => setCategoryForm({ ...categoryForm, imageUrl: event.target.value })} /></label>
                <label className="admin-form-wide">Description<textarea required maxLength={500} rows={3} value={categoryForm.description} onChange={(event) => setCategoryForm({ ...categoryForm, description: event.target.value })} /></label>
                <label className="admin-form-wide admin-checkboxes"><input type="checkbox" checked={categoryForm.active} onChange={(event) => setCategoryForm({ ...categoryForm, active: event.target.checked })} /> Visible in the customer catalog</label>
                <div className="admin-form-actions admin-form-wide"><button className="button button-dark" type="submit">{editingCategory === null ? "Create category" : "Save category"} <Check size={15} /></button>{editingCategory !== null && <button className="button button-secondary" type="button" onClick={() => { setEditingCategory(null); setCategoryForm({ name: "", description: "", imageUrl: "", active: true }); }}>Cancel</button>}</div>
              </form>
              <div className="marketing-items">{categories.map((category) => <div key={category.id}><span><strong>{category.name}</strong><small>{category.description} · {category.active ? "Visible" : "Hidden"}</small></span><button type="button" onClick={() => { setEditingCategory(category.id); setCategoryForm({ name: category.name, description: category.description, imageUrl: category.imageUrl, active: category.active }); }}>Edit</button></div>)}</div>
            </section>
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">BRAND DIRECTORY</span><h2>{editingBrand === null ? "Create brand" : "Edit brand"}</h2></div></div>
              <form className="admin-form" onSubmit={saveBrand}>
                <label>Brand name<input required maxLength={100} value={brandForm.name} onChange={(event) => setBrandForm({ ...brandForm, name: event.target.value })} /></label>
                <label>Logo URL <span className="optional-label">optional</span><input type="url" maxLength={1000} value={brandForm.logoUrl} onChange={(event) => setBrandForm({ ...brandForm, logoUrl: event.target.value })} /></label>
                <div className="admin-form-actions admin-form-wide"><button className="button button-dark" type="submit">{editingBrand === null ? "Create brand" : "Save brand"} <Check size={15} /></button>{editingBrand !== null && <button className="button button-secondary" type="button" onClick={() => { setEditingBrand(null); setBrandForm({ name: "", logoUrl: "" }); }}>Cancel</button>}</div>
              </form>
              <div className="marketing-items">{brands.map((brand) => <div key={brand.id}><span><strong>{brand.name}</strong><small>{brand.logoUrl || "No logo URL"}</small></span><button type="button" onClick={() => { setEditingBrand(brand.id); setBrandForm({ name: brand.name, logoUrl: brand.logoUrl ?? "" }); }}>Edit</button></div>)}</div>
            </section>
          </div>
        )}
        {section === "customers" && (
          <section className="admin-panel">
            <div className="section-heading"><div><span className="section-kicker">CUSTOMER CARE</span><h2>Customer accounts</h2></div></div>
            <form className="admin-search" onSubmit={async (event) => { event.preventDefault(); try { setCustomers(await shopnestApi.getAdminCustomers(query)); } catch (reason) { setError(reason instanceof Error ? reason.message : "Could not search customers."); } }}><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search name or email" /><button className="button button-secondary" type="submit">Search</button></form>
            <div className="admin-table-wrap"><table className="admin-table"><thead><tr><th>Customer</th><th>Orders</th><th>Total spend</th><th>Status</th><th>Account action</th></tr></thead><tbody>{customers.map((customer) => <tr key={customer.id}><td><strong>{customer.fullName}</strong><small>{customer.email}{customer.phone ? ` · ${customer.phone}` : ""}</small></td><td>{customer.orderCount}</td><td>{inr.format(customer.spend)}</td><td>{customer.status}</td><td><button className="table-action-button" type="button" onClick={() => void changeCustomerStatus(customer)}>{customer.status === "ACTIVE" ? "Suspend" : "Reactivate"}</button></td></tr>)}</tbody></table></div>
          </section>
        )}
        {section === "marketing" && (
          <div className="marketing-grid">
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">PROMOTIONS</span><h2>Create coupon</h2></div></div>
              <form className="admin-form" onSubmit={createCoupon}>
                <label>Code<input required maxLength={40} value={couponForm.code} onChange={(event) => setCouponForm({ ...couponForm, code: event.target.value.toUpperCase() })} /></label>
                <label>Description<input required maxLength={255} value={couponForm.description} onChange={(event) => setCouponForm({ ...couponForm, description: event.target.value })} /></label>
                <label>Discount type<select value={couponForm.discountType} onChange={(event) => setCouponForm({ ...couponForm, discountType: event.target.value })}><option value="PERCENT">Percentage</option><option value="FIXED">Fixed amount</option></select></label>
                <label>Discount value<input required min="0.01" step="0.01" type="number" value={couponForm.discountValue} onChange={(event) => setCouponForm({ ...couponForm, discountValue: Number(event.target.value) })} /></label>
                <label>Minimum order<input min="0" step="0.01" type="number" value={couponForm.minimumOrder} onChange={(event) => setCouponForm({ ...couponForm, minimumOrder: Number(event.target.value) })} /></label>
                <label>Usage limit<input min="0" type="number" value={couponForm.usageLimit} onChange={(event) => setCouponForm({ ...couponForm, usageLimit: Number(event.target.value) })} /></label>
                <label>Starts<input required type="datetime-local" value={couponForm.startsAt} onChange={(event) => setCouponForm({ ...couponForm, startsAt: event.target.value })} /></label>
                <label>Expires<input required type="datetime-local" value={couponForm.expiresAt} onChange={(event) => setCouponForm({ ...couponForm, expiresAt: event.target.value })} /></label>
                <button className="button button-dark admin-form-wide" type="submit">Create coupon <Plus size={15} /></button>
              </form>
              <div className="marketing-items">{coupons.map((coupon) => <div key={coupon.id}><span><strong>{coupon.code}</strong><small>{coupon.description} · {coupon.discountType === "PERCENT" ? `${coupon.discountValue}%` : inr.format(coupon.discountValue)}</small></span><button type="button" onClick={() => void toggleCoupon(coupon)}>{coupon.active ? "Disable" : "Enable"}</button></div>)}</div>
            </section>
            <section className="admin-panel">
              <div className="section-heading"><div><span className="section-kicker">STOREFRONT EDITION</span><h2>Promotional banners</h2></div></div>
              <form className="admin-form" onSubmit={createBanner}>
                <label>Title<input required maxLength={160} value={bannerForm.title} onChange={(event) => setBannerForm({ ...bannerForm, title: event.target.value })} /></label>
                <label>Subtitle<input required maxLength={255} value={bannerForm.subtitle} onChange={(event) => setBannerForm({ ...bannerForm, subtitle: event.target.value })} /></label>
                <label className="admin-form-wide">Image URL<input required type="url" maxLength={1000} value={bannerForm.imageUrl} onChange={(event) => setBannerForm({ ...bannerForm, imageUrl: event.target.value })} /></label>
                <label>Link URL<input required maxLength={500} value={bannerForm.linkUrl} onChange={(event) => setBannerForm({ ...bannerForm, linkUrl: event.target.value })} /></label>
                <label>Position<input required maxLength={40} value={bannerForm.position} onChange={(event) => setBannerForm({ ...bannerForm, position: event.target.value })} /></label>
                <label>Starts<input required type="datetime-local" value={bannerForm.startsAt} onChange={(event) => setBannerForm({ ...bannerForm, startsAt: event.target.value })} /></label>
                <label>Expires<input required type="datetime-local" value={bannerForm.expiresAt} onChange={(event) => setBannerForm({ ...bannerForm, expiresAt: event.target.value })} /></label>
                <button className="button button-dark admin-form-wide" type="submit">Create banner <Plus size={15} /></button>
              </form>
              <div className="marketing-items">{banners.map((banner) => <div key={banner.id}><span><strong>{banner.title}</strong><small>{banner.position} · {banner.active ? "Active" : "Inactive"}</small></span><button type="button" onClick={() => void toggleBanner(banner)}>{banner.active ? "Disable" : "Enable"}</button></div>)}</div>
            </section>
          </div>
        )}
      </section>
    </Layout>
  );
}

function WishlistPage() {
  const dispatch = useShopDispatch();
  const user = useSelector((state: RootState) => state.auth.user);
  const products = useSelector((state: RootState) => user
    ? state.wishlist.serverProducts ?? []
    : state.wishlist.products);
  const [error, setError] = useState("");

  useEffect(() => {
    if (!user) return;
    let active = true;
    shopnestApi.getWishlist()
      .then((saved) => { if (active) dispatch(setServerWishlist(saved)); })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : "Could not load your wishlist."); });
    return () => { active = false; };
  }, [dispatch, user?.id]);

  return (
    <Layout>
      <section className="wishlist-page">
        <div className="breadcrumbs"><Link to="/">Home</Link><span>/</span><span>Your wishlist</span></div>
        <div className="section-heading"><div><span className="section-kicker">SAVED FOR LATER</span><h1>Your wishlist</h1></div><span>{products.length} saved</span></div>
        {error && <div className="form-error" role="alert">{error}</div>}
        {products.length === 0 ? <div className="cart-empty"><Heart size={30} /><h2>A little space for things you love.</h2><p>Tap the heart on a product and it will be waiting here.</p><Link className="button button-dark" to="/products">Browse products <ArrowRight size={16} /></Link></div> : (
          <div className="product-grid">{products.map((product) => <div className="wishlist-card" key={product.id}><ProductCard product={product} /><button className="wishlist-remove" type="button" onClick={() => void toggleSavedProduct(product, Boolean(user), true, dispatch)}><X size={15} /> Remove from wishlist</button></div>)}</div>
        )}
      </section>
    </Layout>
  );
}

function NotFoundPage() {
  return <Layout><div className="cart-empty"><h1>That page wandered off.</h1><p>Let's help you find something else.</p><Link className="button button-dark" to="/">Back to SHOPNEST <ArrowRight size={16} /></Link></div></Layout>;
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<HomePage />} />
      <Route path="/products" element={<CatalogPage />} />
      <Route path="/category/:slug" element={<CatalogPage />} />
      <Route path="/products/:slug" element={<ProductPageView />} />
      <Route path="/cart" element={<CartPage />} />
      <Route path="/checkout" element={<CheckoutPage />} />
      <Route path="/orders/:orderNumber" element={<OrderPage />} />
      <Route path="/admin" element={<AdminPage />} />
      <Route path="/wishlist" element={<WishlistPage />} />
      <Route path="/login" element={<AuthPage />} />
      <Route path="/register" element={<AuthPage register />} />
      <Route path="/account" element={<AccountPage />} />
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
