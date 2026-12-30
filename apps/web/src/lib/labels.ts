import type {
  Appointment,
  AppointmentEvent,
  CashFlowTotal,
  CashMovement,
  ClientCreditEntry,
  ClientPackage,
  Commission,
  ConsentTerm,
  Deposit,
  ExpenseCategory,
  HealthRecordVersion,
  Payable,
  PayablePayment,
  Payment,
  Product,
  RoleInUnit,
  Sale,
  ServiceCosts,
  StockItem,
  StockMovement,
  WaitlistEntry,
  WorkPeriod,
} from "@agendamento-estetica/api-client";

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
  HEALTH_DATA: "Dados de saúde",
  IMAGE_USE: "Uso de imagem",
  MARKETING: "Mensagens de divulgação",
};

export const CONSENT_TYPES = Object.keys(CONSENT_LABELS) as ConsentType[];

export type CommissionType = NonNullable<ServiceCosts["commissionType"]>;

export const COMMISSION_LABELS: Record<CommissionType, string> = {
  PERCENT: "Porcentagem do preço",
  FIXED: "Valor por atendimento",
};

export type CommissionSource = NonNullable<Commission["source"]>;

export const COMMISSION_SOURCE_LABELS: Record<CommissionSource, string> = {
  CAMPAIGN: "Campanha",
  PROFESSIONAL_SERVICE: "Profissional e serviço",
  PROFESSIONAL: "Profissional",
  SERVICE: "Serviço",
  CATEGORY: "Categoria",
};

export type CommissionStatus = Commission["status"];

export const COMMISSION_STATUS_LABELS: Record<CommissionStatus, string> = {
  PAYABLE: "A pagar",
  WAITING_CLIENT: "Aguardando o cliente",
  SETTLED: "Acertada",
  NO_RULE: "Sem regra",
};

export type Bond = Commission["bond"];

export const BOND_LABELS: Record<Bond, string> = {
  EMPLOYEE: "Empregado",
  PARTNER: "Parceiro",
};

export const CASH_FLOW_CATEGORY_LABELS: Record<CashFlowTotal["category"], string> = {
  RECEIPTS: "Dinheiro, Pix e transferências recebidos",
  CARD_DEPOSITS: "Depósitos do cartão",
  REFUNDS: "Devoluções aos clientes",
  EXPENSES: "Contas a pagar",
  COMMISSIONS: "Comissões",
};

export type ExpenseKind = ExpenseCategory["kind"];

export const EXPENSE_KIND_LABELS: Record<ExpenseKind, string> = {
  FIXED: "Fixa",
  VARIABLE: "Variável",
};

export type PayableStatus = Payable["status"];

export const PAYABLE_STATUS_LABELS: Record<PayableStatus, string> = {
  OPEN: "Em aberto",
  PAID: "Paga",
  CANCELLED: "Cancelada",
};

export type PayableMethod = PayablePayment["method"];

export const PAYABLE_METHOD_LABELS: Record<PayableMethod, string> = {
  PIX: "Pix",
  BANK_SLIP: "Boleto",
  BANK_TRANSFER: "Transferência",
  DIRECT_DEBIT: "Débito automático",
  CASH: "Dinheiro",
  DEBIT_CARD: "Cartão de débito",
  CREDIT_CARD: "Cartão de crédito",
};

export type Day = WorkPeriod["day"];

export const DAY_LABELS: Record<Day, string> = {
  MONDAY: "Segunda",
  TUESDAY: "Terça",
  WEDNESDAY: "Quarta",
  THURSDAY: "Quinta",
  FRIDAY: "Sexta",
  SATURDAY: "Sábado",
  SUNDAY: "Domingo",
};

export const DAYS = Object.keys(DAY_LABELS) as Day[];

export type AppointmentStatus = Appointment["status"];

export const STATUS_LABELS: Record<AppointmentStatus, string> = {
  PENDING: "Pendente",
  CONFIRMED: "Confirmado",
  IN_PROGRESS: "Em atendimento",
  COMPLETED: "Concluído",
  CANCELLED: "Cancelado",
  NO_SHOW: "Falta",
};

export type DayPeriod = WaitlistEntry["dayPeriod"];

export const DAY_PERIOD_LABELS: Record<DayPeriod, string> = {
  ANY: "Qualquer horário",
  MORNING: "Manhã, até as 12h",
  AFTERNOON: "Tarde, das 12h às 18h",
  EVENING: "Noite, a partir das 18h",
};

export type Pregnancy = NonNullable<HealthRecordVersion["pregnancy"]>;

export const PREGNANCY_LABELS: Record<Pregnancy, string> = {
  NO: "Não",
  PREGNANT: "Gestante",
  BREASTFEEDING: "Amamentando",
};

export type PaymentMethod = Payment["method"];

export const PAYMENT_METHOD_LABELS: Record<PaymentMethod, string> = {
  CASH: "Dinheiro",
  PIX: "Pix",
  DEBIT_CARD: "Cartão de débito",
  CREDIT_CARD: "Cartão de crédito",
  BANK_TRANSFER: "Transferência",
  PAYMENT_LINK: "Link de pagamento",
  DEPOSIT: "Sinal",
  CLIENT_CREDIT: "Crédito do cliente",
};

/** Formas em que o dinheiro entra ou sai na hora. */
export const MONEY_METHODS = (Object.keys(PAYMENT_METHOD_LABELS) as PaymentMethod[]).filter(
  (method) => method !== "DEPOSIT" && method !== "CLIENT_CREDIT",
);

export type DepositStatus = Deposit["status"];

export const DEPOSIT_STATUS_LABELS: Record<DepositStatus, string> = {
  HELD: "Guardado",
  APPLIED: "Entrou na conta",
  CREDITED: "Virou crédito",
  KEPT: "Retido",
};

export type CancelledBy = NonNullable<AppointmentEvent["cancelledBy"]>;

export const CANCELLED_BY_LABELS: Record<CancelledBy, string> = {
  CLIENT: "O cliente",
  ESTABLISHMENT: "O estabelecimento",
};

export const CASH_MOVEMENT_LABELS: Record<CashMovement["type"], string> = {
  SALE_PAYMENT: "Pagamento",
  SALE_REFUND: "Estorno",
  DEPOSIT: "Sinal",
  CREDIT_PAYOUT: "Devolução de crédito",
  SUPPLY: "Suprimento",
  WITHDRAWAL: "Sangria",
};

export const CREDIT_ENTRY_LABELS: Record<ClientCreditEntry["type"], string> = {
  DEPOSIT: "Sinal não usado",
  SALE_REFUND: "Estorno de uma conta",
  SALE_PAYMENT: "Usado em uma conta",
  PAYOUT: "Devolvido ao cliente",
};

export type SaleStatus = Sale["status"];

export type PackageStatus = ClientPackage["status"];

export const PACKAGE_STATUS_LABELS: Record<PackageStatus, string> = {
  ACTIVE: "Ativo",
  EXPIRED: "Vencido",
  FINISHED: "Concluído",
  CANCELLED: "Cancelado",
};

export type MeasureUnit = Product["measure"];

export const MEASURE_LABELS: Record<MeasureUnit, string> = {
  UNIT: "Unidade",
  MILLILITER: "Mililitro",
  GRAM: "Grama",
};

export type StockAlert = StockItem["alerts"][number];

export const STOCK_ALERT_LABELS: Record<StockAlert, string> = {
  NEGATIVE: "Saldo negativo",
  BELOW_MINIMUM: "Abaixo do mínimo",
  EXPIRING: "Vencido ou perto de vencer",
};

export type StockOperationKind = StockMovement["kind"];

export const STOCK_KIND_LABELS: Record<StockOperationKind, string> = {
  ENTRY: "Entrada",
  CONSUMPTION: "Usado em atendimento",
  INTERNAL_USE: "Uso interno",
  LOSS: "Perda",
  RETURN: "Devolução ao fornecedor",
  COUNT: "Inventário",
  REVERSAL: "Entrada desfeita",
};

export const SALE_STATUS_LABELS: Record<SaleStatus, string> = {
  DUE: "A receber",
  PARTIAL: "Paga em parte",
  PAID: "Paga",
};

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
  "auth.account_created": "Criou a própria conta no aplicativo",
  "auth.account_closed": "Excluiu a própria conta do aplicativo",
  "user.created": "Criou o usuário",
  "user.updated": "Editou o usuário",
  "user.roles_changed": "Alterou os perfis do usuário",
  "user.access_link_issued": "Gerou um link de acesso para",
  "unit.created": "Criou a unidade",
  "unit.updated": "Editou a unidade",
  "unit.image_changed": "Trocou a imagem da unidade",
  "unit.image_removed": "Removeu a imagem da unidade",
  "company.settings_changed": "Mudou as configurações da empresa",
  "company.image_changed": "Trocou a imagem da empresa",
  "company.image_removed": "Removeu a imagem da empresa",
  "appointment.created": "Agendou",
  "appointment.rescheduled": "Remarcou o atendimento de",
  "appointment.status_changed": "Mudou a situação do atendimento de",
  "sale.discounted": "Mudou o desconto da conta de",
  "sale.payment_registered": "Registrou um pagamento de",
  "sale.payment_refunded": "Estornou um pagamento de",
  "product_category.created": "Cadastrou a categoria de produto",
  "product_category.updated": "Editou a categoria de produto",
  "product.created": "Cadastrou o produto",
  "product.updated": "Editou o produto",
  "product.minimum_changed": "Mudou o estoque mínimo de",
  "service.products_changed": "Mudou os produtos usados em",
  "professional.goal_changed": "Mudou a meta mensal de",
  "report.exported": "Baixou o relatório",
  "stock.entered": "Registrou uma entrada no estoque de",
  "stock.withdrawn": "Registrou uma saída do estoque de",
  "stock.counted": "Fez um inventário em",
  "stock.reversed": "Desfez uma entrada no estoque de",
  "package_template.created": "Cadastrou o pacote",
  "package_template.updated": "Editou o pacote",
  "client_package.sold": "Vendeu um pacote para",
  "client_package.extended": "Prorrogou um pacote de",
  "client_package.cancelled": "Cancelou um pacote de",
  "appointment.deposit_registered": "Recebeu o sinal de",
  "appointment.deposit_credited": "Transformou em crédito o sinal de",
  "appointment.deposit_kept": "Reteve o sinal de",
  "client.credit_paid_out": "Devolveu o crédito de",
  "unit.notifications_changed": "Mudou os avisos da unidade",
  "notification.retried": "Reenviou um aviso a um cliente",
  "unit.online_booking_changed": "Mudou a marcação pelo aplicativo na unidade",
  "unit.deposit_policy_changed": "Mudou a regra do sinal da unidade",
  "cash.opened": "Abriu o caixa de",
  "cash.supplied": "Fez um suprimento no caixa de",
  "cash.withdrawn": "Fez uma sangria no caixa de",
  "cash.closed": "Fechou o caixa de",
  "cash.difference_justified": "Justificou a diferença do caixa de",
  "unit.card_terms_changed": "Mudou as taxas do cartão da unidade",
  "unit.card_deposit_settled": "Conferiu um depósito da operadora na unidade",
  "unit.card_deposit_reversed": "Desfez a conferência de um depósito na unidade",
  "unit.opening_balance_changed": "Mudou o saldo inicial da unidade",
  "commission_rule.created": "Criou a regra de comissão",
  "commission_rule.updated": "Mudou a regra de comissão",
  "commission_rule.deleted": "Apagou uma regra de comissão",
  "professional.commission_paid": "Pagou comissões de",
  "professional.commission_payment_reversed": "Desfez um pagamento de comissões de",
  "supplier.created": "Cadastrou o fornecedor",
  "supplier.updated": "Editou o fornecedor",
  "expense_category.created": "Criou a categoria de despesa",
  "expense_category.updated": "Editou a categoria de despesa",
  "payable.created": "Registrou a despesa",
  "payable.updated": "Editou a despesa",
  "payable.paid": "Pagou a despesa",
  "payable.payment_reversed": "Desfez o pagamento da despesa",
  "payable.cancelled": "Cancelou a despesa",
  "client.waitlist_added": "Colocou na lista de espera",
  "client.waitlist_removed": "Tirou da lista de espera",
  "client.created": "Cadastrou o cliente",
  "client.updated": "Editou o cliente",
  "client.deletion_requested": "Pediu a exclusão dos dados de",
  "client.erased": "Apagou os dados pessoais de",
  "client.account_linked": "Ligou à conta do aplicativo o cadastro de",
  "client.account_unlinked": "Desligou da conta do aplicativo o cadastro de",
  "client.whatsapp_refused": "Pediu para não receber mais avisos pelo WhatsApp:",
  "client.whatsapp_accepted": "Aceitou avisos pelo WhatsApp:",
  "notification.texts_submitted": "Enviou os textos dos avisos para aprovação da Meta",
  "client.consent_granted": "Registrou o consentimento de",
  "client.consent_revoked": "Registrou a retirada do consentimento de",
  "client.health_viewed": "Abriu a ficha de saúde de",
  "client.health_saved": "Salvou a ficha de saúde de",
  "client.health_erased": "Apagou a ficha de saúde de",
  "consent_term.published": "Publicou um termo de consentimento",
  "professional.created": "Cadastrou o profissional",
  "professional.updated": "Editou o profissional",
  "professional.schedule_changed": "Alterou os horários de trabalho de",
  "professional.block_created": "Bloqueou a agenda de",
  "professional.block_deleted": "Liberou um bloqueio da agenda de",
  "unit.block_created": "Bloqueou a agenda da unidade",
  "unit.block_deleted": "Liberou um bloqueio da agenda da unidade",
  "service.created": "Criou o serviço",
  "service.updated": "Editou o serviço",
  "service_category.created": "Criou a categoria",
  "service_category.updated": "Editou a categoria",
  "resource.created": "Criou a sala ou o equipamento",
  "resource.updated": "Editou a sala ou o equipamento",
  "resource_type.created": "Criou o tipo de sala ou equipamento",
  "resource_type.updated": "Editou o tipo de sala ou equipamento",
  "role.permissions_changed": "Alterou as permissões do perfil",
};

export const FIELD_LABELS: Record<string, string> = {
  name: "Nome",
  email: "E-mail",
  phone: "Telefone",
  active: "Ativo",
  roles: "Perfis",
  timeZone: "Fuso horário",
  color: "Cor",
  address: "Endereço",
  cpf: "CPF",
  whatsapp: "WhatsApp",
  birthDate: "Data de nascimento",
  preferences: "Preferências",
  notes: "Observações",
  consentType: "Termo",
  termVersion: "Versão",
  category: "Categoria",
  description: "Descrição",
  durationMinutes: "Duração",
  bufferMinutes: "Intervalo depois",
  price: "Preço",
  estimatedCost: "Custo estimado",
  bond: "Vínculo",
  commissionSource: "Regra por",
  startsOn: "Início",
  endsOn: "Fim",
  commissionsEnabled: "Trabalha com comissão",
  commissionType: "Tipo de comissão",
  commissionValue: "Valor da comissão",
  resourceTypes: "Salas e equipamentos exigidos",
  resourceType: "Tipo",
  specialties: "Especialidades",
  account: "Usuário ligado",
  units: "Unidades",
  services: "Serviços",
  schedule: "Horários",
  startsAt: "Início",
  endsAt: "Fim",
  appointmentStatus: "Situação",
  professionals: "Profissionais",
  discount: "Desconto",
  total: "Total",
  amount: "Valor",
  paymentMethod: "Forma de pagamento",
  noticeHours: "Horas de antecedência",
  onlineBooking: "Marcação pelo aplicativo",
  leadHours: "Antecedência mínima do pedido, em horas",
  daysAhead: "Dias de agenda abertos",
  appEnabled: "Envio pelo aplicativo",
  emailEnabled: "Envio por e-mail",
  whatsappEnabled: "Envio pelo WhatsApp",
  whatsappNotices: "Aceita avisos pelo WhatsApp",
  reminderHours: "Antecedência do lembrete, em horas",
  packageDays: "Aviso de vencimento do pacote, em dias",
  disabledTypes: "Avisos desligados",
  anticipated: "Parcelas caem de uma vez",
  cardRates: "Taxas",
  openingAmount: "Troco inicial",
  countedAmount: "Contado",
  expectedAmount: "Esperado",
  difference: "Diferença",
  document: "CNPJ ou CPF",
  expenseKind: "Tipo",
  dueOn: "Vencimento",
  asOf: "Dia",
  referenceMonth: "Mês da despesa",
  months: "Meses",
  package: "Pacote",
  sessions: "Sessões",
  validityDays: "Validade em dias",
  expiresOn: "Validade",
  credit: "Crédito",
  measure: "Medida",
  tracksLots: "Controla validade",
  minimum: "Estoque mínimo",
  products: "Produtos",
  cost: "Valor",
  goalRevenue: "Meta de faturamento",
  goalAppointments: "Meta de atendimentos",
  goalMonth: "A partir de",
  report: "Relatório",
  format: "Arquivo",
  filters: "Filtros",
};
