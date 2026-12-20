import { useEffect, useRef, useState, type FormEvent } from "react";
import { X, Trash2, Search } from "lucide-react";
import { api, message, statuses, type Game } from "./api";

const platforms = [
  "PC",
  "PlayStation 5",
  "PlayStation 4",
  "PlayStation 3",
  "PlayStation 2",
  "PlayStation",
  "PS Vita",
  "PSP",
  "Xbox Series X/S",
  "Xbox One",
  "Xbox 360",
  "Xbox",
  "Nintendo Switch 2",
  "Nintendo Switch",
  "Nintendo 3DS",
  "Nintendo DS",
  "Wii U",
  "Wii",
  "GameCube",
  "Nintendo 64",
  "SNES",
  "NES",
  "Game Boy Advance",
  "Android",
  "iOS",
  "macOS",
  "Linux",
  "Web",
  "Outra",
];

function platformNames(value?: string) {
  return [
    ...new Set(
      (value ?? "")
        .split(",")
        .map((p) => p.trim())
        .filter(Boolean),
    ),
  ];
}

type Result = {
  id: number;
  nome: string;
  dataLancamento?: string;
  capaUrl?: string;
};
export function Editor({
  target,
  close,
  saved,
}: {
  target: Game | "novo";
  close: () => void;
  saved: () => void;
}) {
  const g = typeof target === "string" ? null : target;
  const dialog = useRef<HTMLDialogElement>(null);
  const tabs = g
    ? [
        "Cadastro",
        "Progresso",
        "Datas",
        "Avaliação",
        ...(!g.rawgId ? ["Buscar"] : []),
      ]
    : ["Buscar", "Cadastrar"];
  const [tab, setTab] = useState(tabs[0]),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [results, setResults] = useState<Result[]>();
  const savedPlatforms = platformNames(g?.plataforma);
  const [catalog, setCatalog] = useState<string[]>();
  const rawgId = g?.rawgId;
  const loading = !!rawgId && catalog === undefined;
  const options = rawgId
    ? catalog?.length
      ? catalog
      : savedPlatforms
    : [...new Set([...savedPlatforms, ...platforms])];
  const selected =
    savedPlatforms.length === 1 && options.includes(savedPlatforms[0])
      ? savedPlatforms[0]
      : "";
  useEffect(() => {
    if (!rawgId) return;
    let active = true;
    api<{ plataformas?: string }>("rawg/jogos/" + rawgId)
      .then((game) => {
        if (active) setCatalog(platformNames(game.plataformas));
      })
      .catch(() => {
        if (active) setCatalog([]);
      });
    return () => {
      active = false;
    };
  }, [rawgId]);
  const base = "jogos/" + g?.id;
  useEffect(() => {
    dialog.current?.showModal();
  }, []);
  async function run(fn: () => Promise<void>, done = true) {
    setBusy(true);
    setError("");
    try {
      await fn();
      if (done) saved();
    } catch (e) {
      setError(message(e));
    } finally {
      setBusy(false);
    }
  }
  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const form = e.currentTarget;
    if (tab !== "Excluir") {
      const invalid = form.querySelector<
        HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement
      >("input:invalid, select:invalid, textarea:invalid");
      if (invalid) {
        const panel = invalid.closest<HTMLElement>("[data-panel]");
        if (panel?.dataset.panel) setTab(panel.dataset.panel);
        requestAnimationFrame(() => invalid.reportValidity());
        return;
      }
    }
    const d = Object.fromEntries(new FormData(e.currentTarget)) as Record<
      string,
      string
    >;
    if (tab === "Buscar") {
      setResults(undefined);
      return run(
        async () =>
          setResults(
            await api<Result[]>(
              "rawg/jogos?nome=" + encodeURIComponent(d.busca),
            ),
          ),
        false,
      );
    }
    run(async () => {
      if (tab === "Excluir") return api(base, "DELETE");
      const body = {
        nome: d.nome.trim(),
        genero: d.genero || null,
        plataforma: loading ? g?.plataforma : d.plataforma || null,
        status: g && d.status === g.status ? undefined : d.status || null,
        favorito: !!d.favorito,
      };
      if (!g) return api("jogos", "POST", body);

      const horasJogadas = Number(d.horas);
      const notaPessoal = d.nota === "" ? null : Number(d.nota);
      const comentario = d.comentario;
      const alterouHoras = horasJogadas !== g.horasJogadas;
      const jogo = await api<Game>(base, "PUT", {
        ...body,
        horasJogadas: alterouHoras ? horasJogadas : undefined,
        dataInicio:
          d.inicio && d.inicio !== g.dataInicio ? d.inicio : undefined,
        dataConclusao: d.fim && d.fim !== g.dataConclusao ? d.fim : undefined,
        notaPessoal: notaPessoal !== g.notaPessoal ? notaPessoal : undefined,
        comentario:
          comentario !== (g.comentario ?? "") ? comentario : undefined,
      });

      // A prévia anterior só grava avaliação e status automático via PATCH.
      if (
        (jogo.notaPessoal ?? null) !== notaPessoal ||
        (jogo.comentario ?? "") !== comentario
      ) {
        await api(base + "/avaliacao", "PATCH", { notaPessoal, comentario });
      }
      if (
        alterouHoras &&
        horasJogadas > 0 &&
        !jogo.dataConclusao &&
        jogo.status !== "JOGANDO"
      ) {
        await api(base + "/status?status=JOGANDO", "PATCH");
      }
    });
  }
  return (
    <dialog
      ref={dialog}
      onCancel={(e) => {
        e.preventDefault();
        if (!busy) close();
      }}
    >
      <div className="row">
        <h3>{g?.nome ?? "Adicionar jogo"}</h3>
        <button disabled={busy} aria-label="Fechar" onClick={close}>
          <X />
        </button>
      </div>
      <div className="tabs">
        {tabs.map((t) => (
          <button
            key={t}
            aria-pressed={tab === t}
            disabled={busy}
            className={tab === t ? "active" : ""}
            onClick={() => {
              setTab(t);
              setError("");
            }}
          >
            {t}
          </button>
        ))}
      </div>
      <form noValidate onSubmit={submit}>
        <fieldset disabled={busy}>
          <fieldset disabled={tab === "Buscar" || tab === "Excluir"}>
            <div
              data-panel={g ? "Cadastro" : "Cadastrar"}
              hidden={tab !== "Cadastro" && tab !== "Cadastrar"}
            >
              <label>
                Nome
                <input
                  name="nome"
                  required
                  maxLength={255}
                  defaultValue={g?.nome}
                />
              </label>
              <div className="pair">
                <label>
                  Gênero
                  <input
                    name="genero"
                    maxLength={255}
                    defaultValue={g?.genero}
                  />
                </label>
                <label>
                  Plataforma
                  <select
                    key={loading ? "loading" : "ready"}
                    name="plataforma"
                    disabled={loading || !options.length}
                    required={
                      savedPlatforms.length > 1 ||
                      (!!rawgId && options.length > 0)
                    }
                    defaultValue={loading ? "" : selected}
                  >
                    <option value="">
                      {loading
                        ? "Carregando…"
                        : options.length
                          ? "Selecione"
                          : "Indisponível"}
                    </option>
                    {!loading &&
                      options.map((p) => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                  </select>
                </label>
              </div>
              {catalog?.length === 0 && (
                <p role="status">
                  Não foi possível confirmar as plataformas. Apenas os dados já
                  salvos estão disponíveis.
                </p>
              )}
              <label>
                Status
                <select
                  name="status"
                  defaultValue={g ? g.status || "" : "QUERO_JOGAR"}
                >
                  {g && !g.status && <option value="">Sem status</option>}
                  {Object.entries(statuses).map(([k, v]) => (
                    <option key={k} value={k}>
                      {v}
                    </option>
                  ))}
                </select>
              </label>
              <label className="check">
                <input
                  type="checkbox"
                  name="favorito"
                  defaultChecked={g?.favorito}
                />
                Favorito
              </label>
            </div>
            {g && (
              <>
                <div data-panel="Progresso" hidden={tab !== "Progresso"}>
                  <label>
                    Total de horas jogadas
                    <input
                      name="horas"
                      type="number"
                      required
                      min="0"
                      max="9999999.99"
                      step="0.01"
                      defaultValue={g?.horasJogadas ?? 0}
                    />
                  </label>
                </div>
                <div data-panel="Datas" hidden={tab !== "Datas"}>
                  <label>
                    Início
                    <input
                      type="date"
                      name="inicio"
                      defaultValue={g?.dataInicio}
                    />
                  </label>
                  <label>
                    Conclusão
                    <input
                      type="date"
                      name="fim"
                      defaultValue={g?.dataConclusao}
                    />
                  </label>
                  <p>Registrar a conclusão marca o jogo como zerado.</p>
                </div>
                <div data-panel="Avaliação" hidden={tab !== "Avaliação"}>
                  <label>
                    Nota
                    <select name="nota" defaultValue={g?.notaPessoal ?? ""}>
                      {g?.notaPessoal == null && (
                        <option value="">Sem avaliação</option>
                      )}
                      {Array.from({ length: 11 }, (_, n) => (
                        <option key={n} value={n}>
                          {n}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Comentário
                    <textarea
                      rows={5}
                      maxLength={1000}
                      name="comentario"
                      defaultValue={g?.comentario}
                    />
                  </label>
                </div>
              </>
            )}
          </fieldset>
          {tab === "Excluir" && (
            <p>
              Excluir este jogo e todo o seu progresso? Esta ação é permanente.
            </p>
          )}
          <fieldset hidden={tab !== "Buscar"} disabled={tab !== "Buscar"}>
            <label>
              Nome do jogo
              <input
                name="busca"
                required
                placeholder="Digite o nome do jogo"
                defaultValue={g?.nome}
              />
            </label>
            <button className="primary">
              <Search />
              Pesquisar
            </button>
            {results?.length === 0 && <p>Nenhum jogo encontrado.</p>}
            {results?.map((r) => (
              <div className="result" key={r.id}>
                {r.capaUrl && (
                  <img referrerPolicy="no-referrer" src={r.capaUrl} alt="" />
                )}
                <span>
                  {r.nome} {r.dataLancamento?.slice(0, 4)}
                </span>
                <button
                  type="button"
                  onClick={() =>
                    run(() =>
                      api(
                        g ? base + "/rawg/" + r.id : "jogos/importar/" + r.id,
                        g ? "PATCH" : "POST",
                      ),
                    )
                  }
                >
                  {g ? "Vincular" : "Adicionar"}
                </button>
              </div>
            ))}
          </fieldset>
          {error && <p role="alert">{error}</p>}
          {tab !== "Buscar" && (
            <div className="row">
              {g && tab === "Cadastro" && (
                <button
                  className="danger"
                  type="button"
                  onClick={() => setTab("Excluir")}
                >
                  <Trash2 />
                  Excluir
                </button>
              )}
              <button className="primary">
                {busy
                  ? "Aguarde…"
                  : tab === "Excluir"
                    ? "Confirmar exclusão"
                    : "Salvar"}
              </button>
            </div>
          )}
        </fieldset>
      </form>
    </dialog>
  );
}
