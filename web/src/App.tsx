import React, { useEffect, useMemo, useState } from 'react';
import { Link, Route, Routes, useLocation, useParams } from 'react-router-dom';
import { Download, ExternalLink, Search, ShieldCheck, Smartphone, Star } from 'lucide-react';
import {
  fetchAppById,
  fetchAppReviews,
  fetchCategories,
  fetchPublishedApps,
  fetchStoreConfig,
  WebCategory,
  WebReview,
  WebStoreApp,
  WebStoreConfig
} from './firebase';

function formatBytes(bytes: number): string {
  if (!bytes || bytes <= 0) return '—';
  const mb = bytes / (1024 * 1024);
  return mb >= 1 ? `${mb.toFixed(1)} MB` : `${Math.round(bytes / 1024)} KB`;
}

export default function App() {
  const [lang, setLang] = useState<'ar' | 'en'>('ar');
  const [apps, setApps] = useState<WebStoreApp[]>([]);
  const [categories, setCategories] = useState<WebCategory[]>([]);
  const [config, setConfig] = useState<WebStoreConfig>({});
  const [loading, setLoading] = useState(true);
  const location = useLocation();
  const isAr = lang === 'ar';

  useEffect(() => {
    document.documentElement.lang = lang;
    document.documentElement.dir = isAr ? 'rtl' : 'ltr';
  }, [lang, isAr]);

  useEffect(() => {
    Promise.all([fetchPublishedApps(), fetchCategories(), fetchStoreConfig()])
      .then(([loadedApps, loadedCats, loadedConfig]) => {
        setApps(loadedApps);
        setCategories(loadedCats);
        setConfig(loadedConfig);
      })
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <header className="topbar">
        <div className="topbar-inner">
          <Link to="/" className="brand">
            <div className="star-crest">★</div>
            <div>
              <div className="brand-title">NAJM STORE</div>
              <div style={{ fontSize: '0.78rem', color: '#00E5FF' }}>
                {isAr ? 'متجر نجم للتطبيقات' : 'Official App Marketplace'}
              </div>
            </div>
          </Link>

          <nav className="nav-links">
            <Link to="/" className={`nav-pill ${location.pathname === '/' ? 'active' : ''}`}>
              {isAr ? 'الرئيسية' : 'Home'}
            </Link>
            <Link to="/search" className={`nav-pill ${location.pathname === '/search' ? 'active' : ''}`}>
              {isAr ? 'البحث' : 'Search'}
            </Link>
            <Link to="/download-store" className={`nav-pill ${location.pathname === '/download-store' ? 'active' : ''}`}>
              {isAr ? 'تحميل التطبيق' : 'Get Store APK'}
            </Link>
            <Link to="/about" className={`nav-pill ${location.pathname === '/about' ? 'active' : ''}`}>
              {isAr ? 'عن المتجر' : 'About'}
            </Link>
            <button className="lang-btn" onClick={() => setLang(isAr ? 'en' : 'ar')}>
              {isAr ? 'EN' : 'عربي'}
            </button>
          </nav>
        </div>
      </header>

      <main className="shell">
        <Routes>
          <Route path="/" element={<HomePage apps={apps} categories={categories} config={config} loading={loading} isAr={isAr} />} />
          <Route path="/search" element={<SearchPage apps={apps} categories={categories} isAr={isAr} />} />
          <Route path="/app/:appId" element={<AppDetailPage cachedApps={apps} isAr={isAr} />} />
          <Route path="/download-store" element={<DownloadStorePage config={config} isAr={isAr} />} />
          <Route path="/about" element={<StaticInfoPage title={isAr ? 'عن متجر نجم' : 'About NAJM STORE'} body={config.aboutText || (isAr ? 'متجر نجم منصة متكاملة لتوزيع تطبيقات Android بتوقيع رقمي موثّق وبصمة SHA-256.' : 'NAJM STORE is a dedicated Android app distribution platform with SHA-256 package verification.')} />} />
          <Route path="/privacy" element={<StaticInfoPage title={isAr ? 'سياسة الخصوصية' : 'Privacy Policy'} body={config.privacyText || (isAr ? 'نحترم خصوصيتك ولا نطلب صلاحيات وصول شاملة للملفات؛ تتم معالجة الحسابات بأمان عبر Firebase.' : 'NAJM STORE protects user data via Firebase Authentication and strict Firestore security rules.')} />} />
          <Route path="/terms" element={<StaticInfoPage title={isAr ? 'شروط الاستخدام' : 'Terms of Use'} body={config.termsText || (isAr ? 'يُحظر نشر تطبيقات خبيثة أو منتحلة، وتخضع طلبات الحسابات التجارية لمراجعة المالك.' : 'Commercial publishers are verified by the store owner. Malicious packages are strictly prohibited.')} />} />
          <Route path="/support" element={<StaticInfoPage title={isAr ? 'الدعم الفني' : 'Support'} body={`${isAr ? 'للتواصل مع إدارة متجر نجم:' : 'Contact NAJM STORE Support:'} ${config.supportEmail || 'tiknegm@gmail.com'}`} />} />
        </Routes>
      </main>

      <footer className="footer">
        <div className="footer-inner">
          <div>NAJM STORE – متجر نجم © {new Date().getFullYear()}</div>
          <div style={{ display: 'flex', gap: 16 }}>
            <Link to="/privacy">{isAr ? 'الخصوصية' : 'Privacy'}</Link>
            <Link to="/terms">{isAr ? 'الشروط' : 'Terms'}</Link>
            <Link to="/support">{isAr ? 'الدعم' : 'Support'}</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}

function HomePage({
  apps,
  categories,
  config,
  loading,
  isAr
}: {
  apps: WebStoreApp[];
  categories: WebCategory[];
  config: WebStoreConfig;
  loading: boolean;
  isAr: boolean;
}) {
  const [selectedCat, setSelectedCat] = useState<string | null>(null);
  const visibleApps = useMemo(
    () => (selectedCat ? apps.filter((a) => a.categoryId === selectedCat) : apps),
    [apps, selectedCat]
  );

  return (
    <div>
      <section className="hero">
        <div style={{ display: 'inline-flex', alignItems: 'center', gap: 8, color: '#00E5FF', fontWeight: 700 }}>
          <ShieldCheck size={18} />
          <span>{isAr ? 'توزيع رسمي • تحقق SHA-256 • فتح مباشر في التطبيق' : 'Verified SHA-256 • Deep-Linked to Android App'}</span>
        </div>
        <h1>
          {isAr
            ? config.heroTitleAr || 'متجر نجم — الجيل الجديد لتطبيقات الأندرويد'
            : config.heroTitleEn || 'NAJM STORE — Next-Generation Android Marketplace'}
        </h1>
        <p style={{ color: '#94A3B8', maxWidth: 720 }}>
          {isAr
            ? config.heroSubtitleAr || 'تصفح أحدث التطبيقات العربية والعالمية، حمّل ملفات APK مباشرة أو افتح أي تطبيق داخل تطبيق متجر نجم المثبّت على هاتفك.'
            : config.heroSubtitleEn || 'Discover curated Android apps, inspect SHA-256 package signatures, download APKs directly, or open inside the native NAJM STORE Android app.'}
        </p>
        <div className="hero-actions">
          <Link to="/download-store" className="btn-primary">
            <Smartphone size={18} />
            {isAr ? 'تحميل تطبيق NAJM STORE' : 'Download NAJM STORE APK'}
          </Link>
          <a href="najmstore://app/__home__" className="btn-secondary">
            <ExternalLink size={18} />
            {isAr ? 'فتح في التطبيق' : 'Open in Native App'}
          </a>
        </div>
      </section>

      <div style={{ marginTop: 26 }} className="chips">
        <button className={`chip ${!selectedCat ? 'active' : ''}`} onClick={() => setSelectedCat(null)}>
          {isAr ? 'الكل' : 'All'}
        </button>
        {categories.map((cat) => (
          <button
            key={cat.id}
            className={`chip ${selectedCat === cat.id ? 'active' : ''}`}
            onClick={() => setSelectedCat(selectedCat === cat.id ? null : cat.id)}
          >
            {isAr ? cat.nameAr : cat.nameEn}
          </button>
        ))}
      </div>

      {loading ? (
        <p style={{ color: '#94A3B8', padding: '40px 0' }}>{isAr ? 'جاري تحميل الكتالوج...' : 'Loading store catalog...'}</p>
      ) : visibleApps.length === 0 ? (
        <div className="card" style={{ padding: 32, textAlign: 'center' }}>
          <h3>{isAr ? 'لا توجد تطبيقات منشورة في هذا القسم حالياً' : 'No published apps in this category yet'}</h3>
          <p style={{ color: '#94A3B8' }}>
            {isAr ? 'سيظهر هنا كل تطبيق يقوم المالك أو الناشر التجاري بنشره عبر لوحة تحكم متجر نجم.' : 'Apps published from the NAJM STORE Owner Dashboard appear here automatically.'}
          </p>
        </div>
      ) : (
        <div className="grid">
          {visibleApps.map((app) => (
            <AppCard key={app.id} app={app} isAr={isAr} />
          ))}
        </div>
      )}
    </div>
  );
}

function SearchPage({ apps, categories, isAr }: { apps: WebStoreApp[]; categories: WebCategory[]; isAr: boolean }) {
  const [q, setQ] = useState('');
  const [cat, setCat] = useState<string | null>(null);
  const filtered = useMemo(() => {
    const queryLower = q.trim().toLowerCase();
    return apps.filter((a) => {
      const matchQ =
        !queryLower ||
        a.titleAr?.toLowerCase().includes(queryLower) ||
        a.titleEn?.toLowerCase().includes(queryLower) ||
        a.developerName?.toLowerCase().includes(queryLower) ||
        a.packageName?.toLowerCase().includes(queryLower);
      const matchC = !cat || a.categoryId === cat;
      return matchQ && matchC;
    });
  }, [apps, q, cat]);

  return (
    <div style={{ marginTop: 24 }}>
      <h2>{isAr ? 'البحث الذكي في متجر نجم' : 'Search NAJM STORE'}</h2>
      <div className="search-bar">
        <input
          className="search-input"
          value={q}
          onChange={(e) => setQ(e.target.value)}
          placeholder={isAr ? 'ابحث باسم التطبيق، المطور، أو الحزمة...' : 'Search app name, developer, package...'}
        />
      </div>
      <div className="chips">
        <button className={`chip ${!cat ? 'active' : ''}`} onClick={() => setCat(null)}>
          {isAr ? 'الكل' : 'All'}
        </button>
        {categories.map((c) => (
          <button key={c.id} className={`chip ${cat === c.id ? 'active' : ''}`} onClick={() => setCat(cat === c.id ? null : c.id)}>
            {isAr ? c.nameAr : c.nameEn}
          </button>
        ))}
      </div>
      <div className="grid">
        {filtered.map((app) => (
          <AppCard key={app.id} app={app} isAr={isAr} />
        ))}
      </div>
    </div>
  );
}

function AppCard({ app, isAr }: { app: WebStoreApp; isAr: boolean }) {
  return (
    <Link to={`/app/${app.id}`} className="card">
      <div className="app-head">
        {app.iconUrl ? (
          <img className="app-icon" src={app.iconUrl} alt={app.titleEn} />
        ) : (
          <div className="app-icon" style={{ display: 'grid', placeItems: 'center', color: '#00E5FF', fontWeight: 700 }}>
            ★
          </div>
        )}
        <div style={{ minWidth: 0 }}>
          <div style={{ fontWeight: 700, color: '#fff', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
            {isAr ? app.titleAr : app.titleEn}
          </div>
          <div style={{ fontSize: '0.86rem', color: '#00E5FF' }}>{app.developerName}</div>
          <div style={{ fontSize: '0.8rem', color: '#94A3B8', display: 'flex', alignItems: 'center', gap: 8 }}>
            <span>
              <Star size={12} fill="#FBBF24" color="#FBBF24" /> {app.reviewCount > 0 ? app.averageRating.toFixed(1) : '5.0'}
            </span>
            <span>• {formatBytes(app.fileSizeBytes)}</span>
          </div>
        </div>
      </div>
      <p style={{ fontSize: '0.9rem', color: '#94A3B8' }}>{app.shortDescription}</p>
    </Link>
  );
}

function AppDetailPage({ cachedApps, isAr }: { cachedApps: WebStoreApp[]; isAr: boolean }) {
  const { appId } = useParams();
  const [app, setApp] = useState<WebStoreApp | null>(cachedApps.find((a) => a.id === appId) || null);
  const [reviews, setReviews] = useState<WebReview[]>([]);
  const [loading, setLoading] = useState(!app);

  useEffect(() => {
    if (!appId) return;
    fetchAppById(appId)
      .then((res) => setApp(res))
      .finally(() => setLoading(false));
    fetchAppReviews(appId).then(setReviews);
  }, [appId]);

  if (loading) return <p style={{ padding: '40px 0' }}>{isAr ? 'جاري تحميل تفاصيل التطبيق...' : 'Loading app details...'}</p>;
  if (!app) return <div className="card" style={{ marginTop: 24 }}>{isAr ? 'التطبيق غير موجود أو غير منشور.' : 'Application not found.'}</div>;

  const deepLinkUrl = `najmstore://app/${app.id}`;
  const intentFallbackUrl = `intent://app/${app.id}#Intent;scheme=najmstore;package=com.aistudio.najmstore.vxqrmk;end`;

  return (
    <div style={{ marginTop: 24, display: 'grid', gap: 20 }}>
      <div className="card" style={{ padding: 24 }}>
        <div className="app-head">
          {app.iconUrl && <img className="app-icon" style={{ width: 88, height: 88 }} src={app.iconUrl} alt={app.titleEn} />}
          <div>
            <h1 style={{ color: '#fff', fontSize: '1.8rem' }}>{isAr ? app.titleAr : app.titleEn}</h1>
            <div style={{ color: '#00E5FF', fontWeight: 600 }}>{app.developerName}</div>
            <div style={{ color: '#94A3B8', fontSize: '0.88rem' }}>
              {app.packageName} • v{app.latestVersionName} ({app.latestVersionCode}) • {formatBytes(app.fileSizeBytes)}
            </div>
          </div>
        </div>

        <div className="hero-actions" style={{ marginTop: 18 }}>
          <a href={deepLinkUrl} className="btn-primary">
            <ExternalLink size={18} />
            {isAr ? 'فتح في تطبيق NAJM STORE' : 'Open in NAJM STORE App'}
          </a>
          <a href={intentFallbackUrl} className="btn-secondary">
            <Smartphone size={18} />
            {isAr ? 'تشغيل عبر Android Intent' : 'Launch via Android Intent'}
          </a>
          {app.apkUrl && (
            <a href={app.apkUrl} target="_blank" rel="noreferrer" className="btn-secondary">
              <Download size={18} />
              {isAr ? 'تنزيل ملف APK مباشرة' : 'Download Direct APK'}
            </a>
          )}
        </div>
      </div>

      {app.screenshots && app.screenshots.length > 0 && (
        <div className="screenshots">
          {app.screenshots.map((src, i) => (
            <img key={i} className="screenshot-img" src={src} alt={`Screenshot ${i + 1}`} />
          ))}
        </div>
      )}

      <div className="card">
        <h3>{isAr ? 'الوصف والمميزات' : 'Description & Details'}</h3>
        <p style={{ whiteSpace: 'pre-line', color: '#E2E8F0' }}>{app.fullDescription}</p>
        {app.sha256 && (
          <div style={{ marginTop: 12, fontSize: '0.84rem', color: '#10b981' }}>
            SHA-256: <code>{app.sha256}</code>
          </div>
        )}
      </div>

      <div className="card">
        <h3>{isAr ? 'تقييمات المستخدمين' : 'User Reviews'} ({reviews.length})</h3>
        {reviews.length === 0 ? (
          <p style={{ color: '#94A3B8' }}>{isAr ? 'لا توجد مراجعات بعد.' : 'No reviews yet.'}</p>
        ) : (
          reviews.map((r) => (
            <div key={r.id} style={{ borderTop: '1px solid rgba(255,255,255,0.08)', paddingTop: 10 }}>
              <div style={{ fontWeight: 700 }}>{r.authorName} — {'★'.repeat(Math.round(r.rating || 5))}</div>
              <p style={{ color: '#94A3B8' }}>{r.comment}</p>
            </div>
          ))
        )}
      </div>
    </div>
  );
}

function DownloadStorePage({ config, isAr }: { config: WebStoreConfig; isAr: boolean }) {
  return (
    <div className="card" style={{ marginTop: 28, padding: 28 }}>
      <h1 style={{ color: '#fff' }}>{isAr ? 'تحميل تطبيق NAJM STORE الرسمي للاندرويد' : 'Download Official NAJM STORE APK'}</h1>
      <p style={{ color: '#94A3B8' }}>
        {isAr
          ? 'احصل على تجربة المتجر الكاملة مع التحقق التلقائي من بصمة SHA-256، التنزيل والتثبيت المباشر، التقييمات، وطلب الحساب التجاري للناشرين.'
          : 'Install the native Android client for instant APK verification, updates, notifications, and owner/commercial publishing tools.'}
      </p>
      <div className="hero-actions">
        {config.storeApkUrl ? (
          <a href={config.storeApkUrl} className="btn-primary">
            <Download size={18} />
            {isAr ? 'تحميل NAJM STORE APK' : 'Download APK'}
          </a>
        ) : (
          <div style={{ color: '#00E5FF' }}>
            {isAr
              ? 'يرجى رفع نسخة المتجر عبر GitHub Releases أو تحديد storeApkUrl في إعدادات المتجر.'
              : 'Build the signed APK via GitHub Actions Releases or set storeApkUrl in storeConfig.'}
          </div>
        )}
      </div>
    </div>
  );
}

function StaticInfoPage({ title, body }: { title: string; body: string }) {
  return (
    <div className="card" style={{ marginTop: 28, padding: 28 }}>
      <h1 style={{ color: '#fff' }}>{title}</h1>
      <p style={{ whiteSpace: 'pre-line', color: '#E2E8F0' }}>{body}</p>
    </div>
  );
}
