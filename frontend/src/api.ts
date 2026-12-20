export const statuses = {
  QUERO_JOGAR: "Quero jogar",
  JOGANDO: "Jogando",
  ZERADO: "Zerado",
  JOGADO: "Jogado",
  ABANDONADO: "Abandonado",
};
export type Status = keyof typeof statuses;
export type Game = {
  id: number;
  nome: string;
  genero?: string;
  plataforma?: string;
  capaUrl?: string;
  favorito: boolean;
  status?: Status;
  horasJogadas: number;
  notaPessoal?: number;
  comentario?: string;
  dataInicio?: string;
  dataConclusao?: string;
  rawgId?: number;
};
export type Page = {
  conteudo: Game[];
  totalPaginas: number;
  totalElementos: number;
};
export type Ranking = { nome: string; quantidade: number }[];
export type Stats = {
  totalJogos: number;
  totalFavoritos: number;
  mediaAvaliacoes: number | null;
  totalHorasJogadas: number;
  percentualZerados: number;
  jogosPorStatus: Record<Status, number>;
  semStatus: number;
  rankingGeneros: Ranking;
  rankingPlataformas: Ranking;
};

export async function api<T = void>(
  path: string,
  method = "GET",
  body?: unknown,
): Promise<T> {
  const token = sessionStorage.getItem("jwt");
  const res = await fetch("/api/" + path, {
    method,
    headers: {
      ...(token ? { Authorization: "Bearer " + token } : {}),
      ...(body ? { "Content-Type": "application/json" } : {}),
    },
    body: JSON.stringify(body),
  });
  if (res.status === 401 && token === sessionStorage.getItem("jwt") && token) {
    sessionStorage.removeItem("jwt");
    sessionStorage.removeItem("email");
    location.reload();
  }
  if (res.status === 204) return undefined as T;
  const data = await res.json().catch(() => null);
  if (!res.ok && /rawg/i.test(data?.mensagem ?? "")) {
    throw new Error(
      res.status === 409
        ? "Este jogo já está vinculado à biblioteca."
        : "A busca está indisponível no momento. Tente novamente mais tarde.",
    );
  }
  if (!res.ok || data === null)
    throw new Error(
      data?.mensagem ??
        (res.status === 404
          ? "Jogo não encontrado."
          : "Confira se a API está em execução e tente novamente."),
    );
  return data as T;
}
export const message = (e: unknown) =>
  e instanceof Error ? e.message : "Tente novamente.";
export const number = (n: number) => n.toLocaleString("pt-BR");
