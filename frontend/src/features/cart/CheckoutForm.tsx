import { zodResolver } from '@hookform/resolvers/zod';
import { useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router';
import { z } from 'zod';
import { useAppDispatch, useAppSelector } from '../../app/store';
import { usePlaceOrderMutation } from '../../shared/api';
import { errorMessage, isUncertain } from '../../shared/errors';
import { Button, ErrorNotice, Field, Select } from '../../shared/ui';
import { cartCleared, isUnavailable } from './cartSlice';

const COUNTRIES = { CO: 'Colombia', MX: 'México', AR: 'Argentina', CL: 'Chile', PE: 'Perú', ES: 'España' };

const schema = z.object({
  recipient: z.string().trim().min(1, 'Escribe quién recibe').max(100, 'Máximo 100 caracteres'),
  street: z.string().trim().min(1, 'Escribe la dirección').max(200, 'Máximo 200 caracteres'),
  city: z.string().trim().min(1, 'Escribe la ciudad').max(100, 'Máximo 100 caracteres'),
  postalCode: z.string().trim().regex(/^[A-Za-z0-9 -]{3,10}$/, 'Entre 3 y 10 letras o números'),
  country: z.enum(['CO', 'MX', 'AR', 'CL', 'PE', 'ES']),
});

export function CheckoutForm({ refreshCart }: { refreshCart: () => Promise<boolean> }) {
  const cart = useAppSelector((state) => state.cart);
  const fullName = useAppSelector((state) => state.auth.user?.fullName ?? '');
  const [placeOrder] = usePlaceOrderMutation();
  const [failure, setFailure] = useState<string>();
  // Reintentar el mismo pedido reutiliza la clave: si la respuesta se perdió, no se cobra dos veces.
  const attempt = useRef({ fingerprint: '', key: '', uncertain: false });
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const { register, handleSubmit, formState } = useForm({
    resolver: zodResolver(schema),
    defaultValues: { recipient: fullName, street: '', city: '', postalCode: '', country: 'CO' as const },
  });
  const { errors } = formState;

  const submit = handleSubmit(async (shippingAddress) => {
    setFailure(undefined);
    const order = { items: cart.map(({ productId, quantity }) => ({ productId, quantity })), shippingAddress };
    const fingerprint = JSON.stringify(order);
    // Si no se sabe qué pasó con el intento anterior, se repite tal cual: actualizar el carrito cambiaría
    // el pedido y podría duplicarlo.
    const retrying = attempt.current.uncertain && attempt.current.fingerprint === fingerprint;
    if (!retrying && (await refreshCart())) return;
    if (attempt.current.fingerprint !== fingerprint) attempt.current = { fingerprint, key: crypto.randomUUID(), uncertain: false };
    try {
      const { id } = await placeOrder({ ...order, idempotencyKey: attempt.current.key }).unwrap();
      await navigate('/pedidos', { state: { placedOrderId: id } });
      dispatch(cartCleared());
    } catch (error) {
      attempt.current.uncertain = isUncertain(error);
      setFailure(errorMessage(error));
    }
  });

  return (
    <form noValidate onSubmit={(event) => void submit(event)} className="space-y-4 pt-5">
      <h2 className="text-lg font-bold">Datos de envío</h2>
      <Field label="Quién recibe" autoComplete="name" error={errors.recipient?.message} {...register('recipient')} />
      <Field label="Dirección" autoComplete="street-address" error={errors.street?.message} {...register('street')} />
      <div className="grid grid-cols-2 gap-4">
        <Field label="Ciudad" autoComplete="address-level2" error={errors.city?.message} {...register('city')} />
        <Field label="Código postal" autoComplete="postal-code" error={errors.postalCode?.message} {...register('postalCode')} />
      </div>
      <Select label="País" options={COUNTRIES} autoComplete="country" {...register('country')} />
      {failure && <ErrorNotice message={failure} />}
      <Button type="submit" busy={formState.isSubmitting} disabled={cart.some(isUnavailable)} className="w-full">
        Confirmar pedido
      </Button>
    </form>
  );
}
