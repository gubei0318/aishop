import type { CSSProperties } from 'vue'
import type { ProductCardItem } from '@/types'

export type BrandKey =
  | 'chatgpt'
  | 'claude'
  | 'codex'
  | 'cursor'
  | 'gemini'
  | 'google'
  | 'duolingo'
  | 'network'
  | 'muse'
  | 'default'

export interface BrandTheme {
  key: BrandKey
  brandLabel: string
  styleVars: CSSProperties
}

const BRAND_THEMES: Record<BrandKey, BrandTheme> = {
  chatgpt: {
    key: 'chatgpt',
    brandLabel: 'OpenAI',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #10A37F 0%, #34D399 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(16, 163, 127, 0.065) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#10A37F',
      '--brand-accent-soft': '#ECFDF5',
      '--brand-accent-text': '#047857',
      '--brand-border': '#D1FAE5',
      '--brand-border-hover': '#10A37F',
      '--brand-cta-bg': '#10A37F',
      '--brand-cta-hover': '#0D8C6D',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  claude: {
    key: 'claude',
    brandLabel: 'Anthropic',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #D97757 0%, #E8997A 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, #FAF6F1 0%, #FFFFFF 100%)',
      '--brand-accent': '#D97757',
      '--brand-accent-soft': '#FDF2EE',
      '--brand-accent-text': '#B45334',
      '--brand-border': '#EDE3D8',
      '--brand-border-hover': '#D97757',
      '--brand-cta-bg': '#D97757',
      '--brand-cta-hover': '#C26142',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  codex: {
    key: 'codex',
    brandLabel: 'OpenAI Codex',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #0F172A 0%, #2563EB 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(15, 23, 42, 0.045) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#2563EB',
      '--brand-accent-soft': '#EFF6FF',
      '--brand-accent-text': '#1D4ED8',
      '--brand-border': '#DBEAFE',
      '--brand-border-hover': '#2563EB',
      '--brand-cta-bg': '#0F172A',
      '--brand-cta-hover': '#1E293B',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  cursor: {
    key: 'cursor',
    brandLabel: 'Cursor',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #18181B 0%, #52525B 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(24, 24, 27, 0.04) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#18181B',
      '--brand-accent-soft': '#F4F4F5',
      '--brand-accent-text': '#27272A',
      '--brand-border': '#E4E4E7',
      '--brand-border-hover': '#18181B',
      '--brand-cta-bg': '#18181B',
      '--brand-cta-hover': '#3F3F46',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  gemini: {
    key: 'gemini',
    brandLabel: 'Google Gemini',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #4285F4 0%, #8B5CF6 55%, #06B6D4 100%)',
      '--brand-header-wash':
        'linear-gradient(180deg, rgba(66, 133, 244, 0.06) 0%, rgba(139, 92, 246, 0.025) 60%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#1A73E8',
      '--brand-accent-soft': '#EEF4FF',
      '--brand-accent-text': '#1A56DB',
      '--brand-border': '#DCE7FE',
      '--brand-border-hover': '#4285F4',
      '--brand-cta-bg': 'linear-gradient(90deg, #1A73E8 0%, #5B6CF9 100%)',
      '--brand-cta-hover': 'linear-gradient(90deg, #1557B0 0%, #4F46E5 100%)',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  google: {
    key: 'google',
    brandLabel: 'Google',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #4285F4 0 25%, #EA4335 25% 50%, #FBBC05 50% 75%, #34A853 75% 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(66, 133, 244, 0.045) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#1A73E8',
      '--brand-accent-soft': '#E8F0FE',
      '--brand-accent-text': '#174EA6',
      '--brand-border': '#E0E7FF',
      '--brand-border-hover': '#4285F4',
      '--brand-cta-bg': '#1A73E8',
      '--brand-cta-hover': '#1557B0',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  duolingo: {
    key: 'duolingo',
    brandLabel: 'Duolingo',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #58CC02 0%, #89E219 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(88, 204, 2, 0.06) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#58CC02',
      '--brand-accent-soft': '#F0FDF4',
      '--brand-accent-text': '#3F8F00',
      '--brand-border': '#DCFCE7',
      '--brand-border-hover': '#58CC02',
      '--brand-cta-bg': '#58CC02',
      '--brand-cta-hover': '#46A302',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  network: {
    key: 'network',
    brandLabel: '高速专线',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #F38020 0%, #FB923C 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(243, 128, 32, 0.055) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#F38020',
      '--brand-accent-soft': '#FFF7ED',
      '--brand-accent-text': '#C2410C',
      '--brand-border': '#FFEDD5',
      '--brand-border-hover': '#F38020',
      '--brand-cta-bg': '#EA580C',
      '--brand-cta-hover': '#C2410C',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  muse: {
    key: 'muse',
    brandLabel: 'Muse AI',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #8B5CF6 0%, #EC4899 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(139, 92, 246, 0.055) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#8B5CF6',
      '--brand-accent-soft': '#F5F3FF',
      '--brand-accent-text': '#6D28D9',
      '--brand-border': '#EDE9FE',
      '--brand-border-hover': '#8B5CF6',
      '--brand-cta-bg': 'linear-gradient(90deg, #7C3AED 0%, #DB2777 100%)',
      '--brand-cta-hover': 'linear-gradient(90deg, #6D28D9 0%, #BE185D 100%)',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
  default: {
    key: 'default',
    brandLabel: 'AI小铺',
    styleVars: {
      '--brand-bar': 'linear-gradient(90deg, #D9001B 0%, #E11D48 100%)',
      '--brand-header-wash': 'linear-gradient(180deg, rgba(217, 0, 27, 0.045) 0%, rgba(255, 255, 255, 0) 100%)',
      '--brand-accent': '#D9001B',
      '--brand-accent-soft': '#FFF1F2',
      '--brand-accent-text': '#BE123C',
      '--brand-border': '#E5E7EB',
      '--brand-border-hover': '#D9001B',
      '--brand-cta-bg': '#D9001B',
      '--brand-cta-hover': '#E11D48',
      '--brand-cta-text': '#FFFFFF',
    } as CSSProperties,
  },
}

const KNOWN_KEYS: BrandKey[] = [
  'codex',
  'chatgpt',
  'claude',
  'cursor',
  'gemini',
  'google',
  'duolingo',
  'network',
  'muse',
]

function detectBrandKey(raw: string): BrandKey | null {
  const s = raw.toLowerCase().trim()
  if (!s) return null
  if (s.includes('codex')) return 'codex'
  if (s.includes('chatgpt') || s.includes('openai') || s.includes('gpt')) return 'chatgpt'
  if (s.includes('claude') || s.includes('anthropic')) return 'claude'
  if (s.includes('cursor')) return 'cursor'
  if (s.includes('gemini')) return 'gemini'
  if (s.includes('google')) return 'google'
  if (s.includes('duolingo') || s.includes('多邻国')) return 'duolingo'
  if (s.includes('network') || s.includes('cloudflare') || s.includes('流量')) return 'network'
  if (s.includes('muse')) return 'muse'
  return null
}

export function resolveBrandTheme(
  product: Pick<ProductCardItem, 'categoryCode' | 'iconUrl' | 'title'>
): BrandTheme {
  const code = (product.categoryCode || '').toLowerCase().trim()
  if ((KNOWN_KEYS as string[]).includes(code)) {
    return BRAND_THEMES[code as BrandKey]
  }
  const fromCode = detectBrandKey(code)
  if (fromCode) return BRAND_THEMES[fromCode]

  const iconFile = (product.iconUrl || '').split('/').pop() || ''
  const fromIcon = detectBrandKey(iconFile)
  if (fromIcon) return BRAND_THEMES[fromIcon]

  const fromTitle = detectBrandKey(product.title || '')
  if (fromTitle) return BRAND_THEMES[fromTitle]

  return BRAND_THEMES.default
}
