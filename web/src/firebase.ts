import { initializeApp } from 'firebase/app';
import {
  collection,
  doc,
  getDoc,
  getDocs,
  getFirestore,
  orderBy,
  query,
  where
} from 'firebase/firestore';

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY || 'AIzaSyDqui4YZbbn40pPlgHPu7QTpteJynyzqKY',
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN || 'gen-lang-client-0776019211.firebaseapp.com',
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID || 'gen-lang-client-0776019211',
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET || 'gen-lang-client-0776019211.firebasestorage.app',
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID || '437507651388',
  appId: import.meta.env.VITE_FIREBASE_APP_ID || '1:437507651388:android:0fda714561120476a99039'
};

export const DATABASE_ID =
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ||
  'ai-studio-android-najmstor-ad69cbed-9e0f-4b19-8ea0-7d968dd13bde';

const app = initializeApp(firebaseConfig);
export const db = getFirestore(app, DATABASE_ID);

export interface WebStoreApp {
  id: string;
  packageName: string;
  titleAr: string;
  titleEn: string;
  shortDescription: string;
  fullDescription: string;
  iconUrl?: string;
  bannerUrl?: string;
  screenshots?: string[];
  categoryId: string;
  developerName: string;
  latestVersionCode: number;
  latestVersionName: string;
  apkUrl?: string;
  fileSizeBytes: number;
  sha256?: string;
  signingCertificate?: string;
  minSdk: number;
  downloadCount: number;
  averageRating: number;
  reviewCount: number;
  featuredApp?: boolean;
  pinnedHome?: boolean;
  sectionTag?: string;
  releaseNotes?: string;
  ageRating?: string;
  languageSupport?: string;
  features?: string[];
}

export interface WebCategory {
  id: string;
  nameAr: string;
  nameEn: string;
  sortOrder: number;
}

export interface WebStoreConfig {
  heroTitleAr?: string;
  heroTitleEn?: string;
  heroSubtitleAr?: string;
  heroSubtitleEn?: string;
  storeApkUrl?: string;
  aboutText?: string;
  privacyText?: string;
  termsText?: string;
  supportEmail?: string;
}

export interface WebReview {
  id: string;
  authorName: string;
  rating: number;
  comment: string;
}

export async function fetchPublishedApps(): Promise<WebStoreApp[]> {
  const q = query(collection(db, 'apps'), where('status', '==', 'published'));
  const snap = await getDocs(q);
  return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<WebStoreApp, 'id'>) }));
}

export async function fetchAppById(appId: string): Promise<WebStoreApp | null> {
  const snap = await getDoc(doc(db, 'apps', appId));
  if (!snap.exists()) return null;
  const data = snap.data() as Omit<WebStoreApp, 'id'> & { status?: string };
  if (data.status !== 'published') return null;
  return { id: snap.id, ...data };
}

export async function fetchCategories(): Promise<WebCategory[]> {
  const q = query(collection(db, 'categories'), where('active', '==', true));
  const snap = await getDocs(q);
  return snap.docs
    .map((d) => ({ id: d.id, ...(d.data() as Omit<WebCategory, 'id'>) }))
    .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0));
}

export async function fetchStoreConfig(): Promise<WebStoreConfig> {
  const snap = await getDoc(doc(db, 'storeConfig', 'main'));
  return snap.exists() ? (snap.data() as WebStoreConfig) : {};
}

export async function fetchAppReviews(appId: string): Promise<WebReview[]> {
  const q = query(
    collection(db, 'reviews'),
    where('appId', '==', appId),
    where('moderationStatus', '==', 'approved'),
    orderBy('createdAt', 'desc')
  );
  try {
    const snap = await getDocs(q);
    return snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<WebReview, 'id'>) }));
  } catch {
    const fallback = await getDocs(
      query(collection(db, 'reviews'), where('appId', '==', appId), where('moderationStatus', '==', 'approved'))
    );
    return fallback.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<WebReview, 'id'>) }));
  }
}
