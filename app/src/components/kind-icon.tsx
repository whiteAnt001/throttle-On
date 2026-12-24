import { Coffee, Moon, Route, Utensils } from 'lucide-react-native';

import type { Kind } from '@/api/rides';

const icons = { 카페: Coffee, 야경: Moon, 와인딩: Route, 맛집: Utensils };

export function KindIcon({ kind, color }: { kind: Kind; color: string }) {
  const Icon = icons[kind];
  return <Icon size={24} color={color} strokeWidth={1.5} />;
}
