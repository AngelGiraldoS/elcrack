## Decisiones

- **El enlace lleva el token en el fragmento (`#`)**: no llega al servidor web ni a sus logs. La base solo guarda su hash.
- **La dirección del enlace sale de la configuración**, nunca del encabezado `Host`.
- **La petición se procesa en segundo plano**: el tiempo de respuesta no revela si la cuenta existe.
- **Cambiar la contraseña no desactiva el segundo factor** ni inicia sesión: controlar el correo no basta para entrar.
- **Los fallos del segundo factor suman al mismo bloqueo** de la contraseña. Acertar la contraseña no reinicia el
  contador hasta completar el segundo paso; si no, permitiría probar códigos sin límite.
- **Cada código TOTP sirve una vez**: se guarda el último intervalo usado.
- **Renovar la sesión bloquea la fila del usuario**, para que un cambio de contraseña simultáneo no deje viva una sesión.

## Límite aceptado

Un access token ya emitido sigue siendo válido hasta 10 minutos después de cambiar la contraseña.
