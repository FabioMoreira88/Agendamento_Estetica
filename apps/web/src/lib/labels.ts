import type { ConsentTerm, RoleInUnit } from "@agendamento-estetica/api-client";

export type RoleCode = RoleInUnit["role"];

export const ROLE_LABELS: Record<RoleCode, string> = {
  ADMIN: "Administrador",
  MANAGER: "Gerente",
  RECEPTIONIST: "Recepcionista",
  PROFESSIONAL: "Profissional",
  CLIENT: "Cliente",
};

export const ROLE_CODES = Object.keys(ROLE_LABELS) as RoleCode[];

export type ConsentType = ConsentTerm["type"];

export const CONSENT_LABELS: Record<ConsentType, string> = {
  DATA_USE: "Uso de dados pessoais",
  IMAGE_USE: "Uso de imagem",
  MARKETING: "Mensagens de divulgação",
};

export const CONSENT_TYPES = Object.keys(CONSENT_LABELS) as ConsentType[];

export const TIME_ZONES: Record<string, string> = {
  "America/Sao_Paulo": "Brasília (Sul, Sudeste, DF, GO)",
  "America/Bahia": "Bahia",
  "America/Fortaleza": "Ceará, Maranhão, Paraíba, Piauí, Rio Grande do Norte",
  "America/Recife": "Pernambuco",
  "America/Maceio": "Alagoas e Sergipe",
  "America/Belem": "Pará (leste) e Amapá",
  "America/Santarem": "Pará (oeste)",
  "America/Araguaina": "Tocantins",
  "America/Campo_Grande": "Mato Grosso do Sul",
  "America/Cuiaba": "Mato Grosso",
  "America/Manaus": "Amazonas",
  "America/Porto_Velho": "Rondônia",
  "America/Boa_Vista": "Roraima",
  "America/Rio_Branco": "Acre",
  "America/Noronha": "Fernando de Noronha",
};

export const STATES = [
  "AC", "AL", "AM", "AP", "BA", "CE", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA",
  "PB", "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO",
];

export const ACTION_LABELS: Record<string, string> = {
  "auth.login": "Entrou no sistema",
  "auth.password_changed": "Alterou a senha",
  "user.created": "Criou o usuário",
  "user.updated": "Editou o usuário",
  "user.roles_changed": "Alterou os perfis do usuário",
  "user.access_link_issued": "Gerou um link de acesso para",
  "unit.created": "Criou a unidade",
  "unit.updated": "Editou a unidade",
  "client.created": "Cadastrou o cliente",
  "client.updated": "Editou o cliente",
  "client.consent_granted": "Registrou o consentimento de",
  "client.consent_revoked": "Registrou a retirada do consentimento de",
  "consent_term.published": "Publicou um termo de consentimento",
  "role.permissions_changed": "Alterou as permissões do perfil",
};

export const FIELD_LABELS: Record<string, string> = {
  name: "Nome",
  email: "E-mail",
  phone: "Telefone",
  active: "Ativo",
  roles: "Perfis",
  timeZone: "Fuso horário",
  address: "Endereço",
  cpf: "CPF",
  whatsapp: "WhatsApp",
  birthDate: "Data de nascimento",
  preferences: "Preferências",
  notes: "Observações",
  consentType: "Termo",
  termVersion: "Versão",
};
