export type Category = { id: number; nome: string; descricao: string };
export type Vehicle = { id: number; marca: string; modelo: string; ano: string; placa: string; descricao: string; valorDiaria: number; imagemUrl: string | null; ativo: boolean; categoriaId: number; cambio: 'MANUAL' | 'AUTOMATICO' | null };
export type User = { id: number; nome: string; email: string; telefone: string; perfil: string };
export type Reservation = { id: number; usuarioId: number; veiculoId: number; usuarioNome: string; veiculoMarca: string; veiculoModelo: string; veiculoImagemUrl?: string | null; dataInicio: string; dataFim: string; valorTotal: number; status: string };
export type Editable = Partial<Category & Vehicle> & { id: number };
