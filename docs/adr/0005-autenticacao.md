# 5. Autenticação e sessões

Data: 2026-12-27. Situação: aceita.

## Decisão

- **Token de acesso:** JWT de 15 minutos, assinado com HS256. Leva só o usuário e a sessão.
- **Permissões:** lidas do banco a cada chamada, em uma única consulta. Desativar alguém ou encerrar uma sessão vale na hora. A proposta previa cache no Redis; ele fica para quando houver medição que o justifique, porque um cache desatualizado manteria o acesso de quem foi desativado.
- **Refresh token:** vale 7 dias sem uso e é trocado a cada renovação. Se um token antigo reaparece, a sessão é encerrada. Há uma tolerância de 20 segundos para duas abas que renovam juntas.
- **Web e aplicativo:** a web recebe o refresh token em cookie `HttpOnly`, `Secure` e `SameSite=Strict`. O aplicativo recebe no corpo da resposta e deve guardá-lo no armazenamento seguro do aparelho.
- **Senhas:** Argon2id, de 10 a 128 caracteres, sem exigir símbolos.
- **Tentativas:** 5 senhas erradas bloqueiam o e-mail por 15 minutos. Também há um limite de 50 por endereço de internet. A resposta não revela se o e-mail existe.
- **Links de uso único:** valem 24 horas. Definir a senha encerra todas as sessões.
- **Perfil restrito a uma unidade:** ainda não libera endpoints da empresa inteira. A conferência por unidade entra com o cadastro de usuários.

O banco guarda só o hash de senhas, refresh tokens e links.

## Consequências

Trocar `JWT_SECRET` invalida os tokens de acesso, e os clientes renovam sozinhos. Alguém mal-intencionado pode bloquear o e-mail de outra pessoa por 15 minutos errando a senha de propósito; um link de uso único desfaz o bloqueio.

A auditoria registra quais dados pessoais mudaram, mas não os valores.
