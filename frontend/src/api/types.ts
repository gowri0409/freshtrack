export type ExpiryStatus = 'FRESH' | 'EXPIRING_SOON' | 'EXPIRED';
export type Disposition = 'ACTIVE' | 'CONSUMED' | 'WASTED';

export interface User {
  id: number;
  name: string;
  email: string;
  phone: string | null;
  emailNotifications: boolean;
  expiryThresholdDays: number;
  /** 0 = alert once only; otherwise repeat every N hours. */
  reminderIntervalHours: number;
  /** False for accounts made with "Sign in with Google" that have not set a password yet. */
  hasPassword: boolean;
}

export interface AuthConfig {
  appName: string;
  /** Null when Google sign-in is not configured on the server. */
  googleClientId: string | null;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface Category {
  id: number;
  name: string;
  itemCount: number;
}

export interface FoodItem {
  id: number;
  name: string;
  categoryId: number | null;
  categoryName: string | null;
  quantity: number;
  unit: string | null;
  purchaseDate: string | null;
  expiryDate: string;
  notes: string | null;
  disposition: Disposition;
  dispositionDate: string | null;
  status: ExpiryStatus;
  daysRemaining: number;
  createdAt: string;
}

export interface FoodItemRequest {
  name: string;
  categoryId: number | null;
  quantity: number | null;
  unit: string | null;
  purchaseDate: string | null;
  expiryDate: string;
  notes: string | null;
}

export interface DashboardSummary {
  totalItems: number;
  freshCount: number;
  expiringSoonCount: number;
  expiredCount: number;
  categoryCount: number;
  expiryThresholdDays: number;
  expiringSoon: FoodItem[];
  recentlyExpired: FoodItem[];
}

export interface Report {
  stats: {
    totalTracked: number;
    active: number;
    consumed: number;
    wasted: number;
    expiredActive: number;
    wasteRatePercent: number | null;
  };
  categoryDistribution: { category: string; fresh: number; expiringSoon: number; expired: number; total: number }[];
  wastageTrend: { month: string; consumed: number; wasted: number; expired: number }[];
  expiredItems: FoodItem[];
}

export interface NotificationEntry {
  id: number;
  foodItemId: number;
  foodItemName: string;
  alertType: 'EXPIRING_SOON' | 'EXPIRED';
  channel: 'EMAIL';
  /** When it was last sent. */
  sentAt: string;
  timesSent: number;
}

export interface NotificationRunResult {
  alertsSent: number;
  channelsUsed: string[];
  skipped: string[];
}

export interface ApiError {
  status: number;
  message: string;
  fieldErrors?: Record<string, string> | null;
}
