import { encode } from 'uqr';

/** Se dibuja en el navegador: el secreto no sale hacia un servicio que genere imágenes. */
export function QrCode({ text, label }: { text: string; label: string }) {
  const { data, size } = encode(text, { border: 4 });
  const path = data.flatMap((row, y) => row.map((dark, x) => (dark ? `M${x} ${y}h1v1h-1z` : ''))).join('');
  return (
    <svg role="img" aria-label={label} viewBox={`0 0 ${size} ${size}`} shapeRendering="crispEdges" className="size-52 rounded-lg bg-white">
      <path d={path} />
    </svg>
  );
}
