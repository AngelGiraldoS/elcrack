import { BookOpen, Cpu, Dumbbell, House, KeyRound, type LucideIcon } from 'lucide-react';
import type { Category } from '../../shared/types';

const ART: Record<Category, { icon: LucideIcon; tone: string }> = {
  ELECTRONICS: { icon: Cpu, tone: 'bg-[#dbe7f3] text-[#1d4568]' },
  HOME: { icon: House, tone: 'bg-[#f4e3d3] text-[#7a4218]' },
  SPORTS: { icon: Dumbbell, tone: 'bg-[#dff0c4] text-[#35590f]' },
  BOOKS: { icon: BookOpen, tone: 'bg-[#f3dde0] text-[#7b2536]' },
  SOFTWARE: { icon: KeyRound, tone: 'bg-[#e4def5] text-[#45308a]' },
};

/** Ilustración por categoría: sin imágenes externas, la CSP puede quedarse en 'self'. */
export function ProductArt({ category, className = '' }: { category: Category; className?: string }) {
  const { icon: Icon, tone } = ART[category];
  return (
    <div aria-hidden className={`grid place-items-center ${tone} ${className}`}>
      <Icon className="size-2/5 max-w-32" strokeWidth={1.25} />
    </div>
  );
}
