import { createRoot } from "react-dom/client";
import { useState, useEffect, type FormEvent } from "react";
import {
  Gamepad2,
  LockKeyhole,
  Mail,
  Eye,
  EyeOff,
  ArrowRight,
  Library,
  ChartNoAxesCombined,
  LogOut,
  Plus,
  Heart,
  Search,
  SlidersHorizontal,
  Clock3,
  Star,
  Trophy,
  ChevronLeft,
  ChevronRight,
  Joystick,
} from "lucide-react";
import {
  api,
  message,
  number,
  statuses,
  type Stats,
  type Game,
  type Page,
  type Ranking,
} from "./api";
import { Scene } from "./scene";
import { Editor } from "./editor";
import "@fontsource/inter/400.css";
import "@fontsource/inter/600.css";
import "@fontsource/space-grotesk/700.css";
import "./style.css";

function Logo() {
  return (
    <div className="logo">
      <Gamepad2 size={36} strokeWidth={2.5} />
      Game<span>Lib</span>
    </div>
  );
}

function Auth() {
  const [signup, setSignup] = useState(false),
    [show, setShow] = useState(false),
    [error, setError] = useState(""),
    [busy, setBusy] = useState(false);
  async function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const creds = Object.fromEntries(new FormData(e.currentTarget));
    setBusy(true);
    setError("");
    try {
      if (signup) {
        await api("auth/cadastro", "POST", creds);
        setSignup(false);
      }
      const { token } = await api<{ token: string }>(
        "auth/login",
        "POST",
        creds,
      );
      sessionStorage.setItem("jwt", token);
      sessionStorage.setItem("email", String(creds.email));
      location.reload();
    } catch (e) {
      setError(message(e));
      setBusy(false);
    }
  }
  return (
    <main className="auth">
      <aside>
        <Scene />
        <Logo />
        <section>
          <small>• &nbsp; SUA BIBLIOTECA PESSOAL</small>
          <h1>
            Cada jogo,
            <br />
            uma <em>história.</em>
          </h1>
          <p>Organize sua coleção e acompanhe cada conquista.</p>
        </section>
      </aside>
      <form onSubmit={submit}>
        <h2>{signup ? "Crie sua conta" : "Boas-vindas!"}</h2>
        <p>
          {signup
            ? "Comece sua biblioteca na GameLib."
            : "Entre para acessar sua biblioteca."}
        </p>
        <label>
          E-mail
          <div className="field">
            <Mail />
            <input
              name="email"
              type="email"
              placeholder="voce@exemplo.com"
              autoComplete="email"
              required
            />
          </div>
        </label>
        <label htmlFor="senha">Senha</label>
        <div className="field">
          <LockKeyhole />
          <input
            id="senha"
            name="senha"
            type={show ? "text" : "password"}
            autoComplete={signup ? "new-password" : "current-password"}
            minLength={8}
            placeholder={
              signup ? "Pelo menos 8 caracteres" : "Digite sua senha"
            }
            required
          />
          <button
            type="button"
            aria-label={show ? "Ocultar senha" : "Mostrar senha"}
            onClick={() => setShow(!show)}
          >
            {show ? <EyeOff /> : <Eye />}
          </button>
        </div>
        {error && <p role="alert">{error}</p>}
        <button className="primary" disabled={busy}>
          {busy ? "Aguarde…" : signup ? "Criar conta" : "Entrar"} <ArrowRight />
        </button>
        <footer>
          {signup ? "Já tem uma conta?" : "Ainda não tem uma conta?"}{" "}
          <button
            type="button"
            disabled={busy}
            onClick={() => {
              setSignup(!signup);
              setError("");
            }}
          >
            {signup ? "Entrar" : "Criar conta"}
          </button>
        </footer>
      </form>
    </main>
  );
}

function Bars({ title, items }: { title: string; items: Ranking }) {
  return (
    <article>
      <h3>{title}</h3>
      {!items.length && <p>Nenhum dado disponível.</p>}
      {items.slice(0, 5).map((i) => (
        <div className="bar" key={i.nome}>
          {i.nome}
          <b>{i.quantidade}</b>
          <div>
            <div
              style={{
                width:
                  (i.quantidade /
                    Math.max(...items.map((x) => x.quantidade), 1)) *
                    100 +
                  "%",
              }}
            />
          </div>
        </div>
      ))}
    </article>
  );
}
function Dashboard({ stats: s }: { stats: Stats }) {
  const items = Object.entries(statuses).map(([k, nome]) => ({
    nome,
    quantidade: s.jogosPorStatus[k as keyof typeof statuses],
  }));
  return (
    <>
      <div className="metrics">
        {[<Library />, <Clock3 />, <Heart />, <Star />].map((icon, i) => (
          <article key={i}>
            {icon}
            <p>{["Jogos", "Horas jogadas", "Favoritos", "Nota média"][i]}</p>
            <h2>
              {
                [
                  s.totalJogos,
                  number(s.totalHorasJogadas),
                  s.totalFavoritos,
                  s.mediaAvaliacoes == null
                    ? "—"
                    : number(s.mediaAvaliacoes) + " / 10",
                ][i]
              }
            </h2>
          </article>
        ))}
      </div>
      <div className="graphs">
        <article>
          <h3>Conclusão</h3>
          <div
            className="ring"
            style={{
              background:
                "conic-gradient(var(--accent) " +
                s.percentualZerados +
                "%,#333143 0)",
            }}
          >
            <b>{number(s.percentualZerados)}%</b>
          </div>
          <p>
            <Trophy /> {s.jogosPorStatus.ZERADO} de {s.totalJogos} zerados
          </p>
          {s.semStatus > 0 && <p>{s.semStatus} sem status</p>}
        </article>
        <Bars title="Por status" items={items} />
        <Bars title="Gêneros mais frequentes" items={s.rankingGeneros} />
        <Bars title="Plataformas" items={s.rankingPlataformas} />
      </div>
    </>
  );
}

function App() {
  const [dash, setDash] = useState(false),
    [edit, setEdit] = useState<Game | "novo">(),
    [data, setData] = useState<Page>(),
    [stats, setStats] = useState<Stats>(),
    [error, setError] = useState(""),
    [refresh, setRefresh] = useState(0);
  const [page, setPage] = useState(0),
    [filters, setFilters] = useState({
      nome: "",
      status: "",
      favorito: "",
      genero: "",
      plataforma: "",
    }),
    [extra, setExtra] = useState(false);
  function filter(k: string, v: string) {
    setFilters({ ...filters, [k]: v });
    setPage(0);
  }
  useEffect(() => {
    let active = true;
    setError("");
    setData(undefined);
    setStats(undefined);
    const timer = setTimeout(async () => {
      try {
        if (dash) {
          const result = await api<Stats>("dashboard");
          if (active) setStats(result);
        } else {
          const query = new URLSearchParams({ page: String(page), size: "12" });
          Object.entries(filters).forEach(([k, v]) => {
            if (v) query.set(k, v);
          });
          const result = await api<Page>("jogos?" + query);
          if (active) {
            if (page && page >= result.totalPaginas)
              setPage(Math.max(0, result.totalPaginas - 1));
            else setData(result);
          }
        }
      } catch (e) {
        if (active) setError(message(e));
      }
    }, 200);
    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [page, filters, refresh, dash]);
  function reload() {
    setEdit(undefined);
    setRefresh((i) => i + 1);
  }
  async function fav(g: Game) {
    try {
      await api("jogos/" + g.id + "/favorito?favorito=" + !g.favorito, "PATCH");
      reload();
    } catch (e) {
      setError(message(e));
    }
  }
  return (
    <>
      <header>
        <nav>
          <Logo />
          <div className="tabs">
            {["Biblioteca", "Dashboard"].map((t, i) => (
              <button
                key={t}
                className={dash === !!i ? "active" : ""}
                onClick={() => setDash(!!i)}
              >
                {i ? <ChartNoAxesCombined /> : <Library />}
                {t}
              </button>
            ))}
          </div>
          <div className="account">
            <span>{sessionStorage.getItem("email")}</span>
            <button
              aria-label="Sair"
              title="Sair"
              onClick={() => {
                sessionStorage.removeItem("jwt");
                sessionStorage.removeItem("email");
                location.reload();
              }}
            >
              <LogOut />
            </button>
          </div>
        </nav>
      </header>
      <main className="content">
        <div className="row">
          <h2>{dash ? "Dashboard" : "Minha biblioteca"}</h2>
          <button className="primary" onClick={() => setEdit("novo")}>
            <Plus />
            Adicionar jogo
          </button>
        </div>
        {error && (
          <p role="alert">
            {error} <button onClick={reload}>Tentar novamente</button>
          </p>
        )}
        {dash ? (
          stats && <Dashboard stats={stats} />
        ) : (
          <>
            <div className="filters">
              <div className="field">
                <Search />
                <input
                  aria-label="Buscar jogo"
                  placeholder="Buscar na biblioteca"
                  value={filters.nome}
                  onChange={(e) => filter("nome", e.target.value)}
                />
              </div>
              <select
                aria-label="Filtrar por status"
                value={filters.status}
                onChange={(e) => filter("status", e.target.value)}
              >
                <option value="">Todos os status</option>
                {Object.entries(statuses).map(([k, v]) => (
                  <option key={k} value={k}>
                    {v}
                  </option>
                ))}
              </select>
              <button
                className={filters.favorito ? "on" : ""}
                aria-pressed={!!filters.favorito}
                onClick={() =>
                  filter("favorito", filters.favorito ? "" : "true")
                }
              >
                <Heart />
                Favoritos
              </button>
              <button
                aria-expanded={extra}
                className={
                  extra || filters.genero || filters.plataforma ? "on" : ""
                }
                onClick={() => setExtra(!extra)}
              >
                <SlidersHorizontal />
                Filtros
              </button>
              {extra && (
                <>
                  {" "}
                  <input
                    placeholder="Gênero"
                    value={filters.genero}
                    onChange={(e) => filter("genero", e.target.value)}
                  />
                  <input
                    placeholder="Plataforma"
                    value={filters.plataforma}
                    onChange={(e) => filter("plataforma", e.target.value)}
                  />
                </>
              )}
            </div>
            {data && (
              <>
                <p>
                  {data.totalElementos}{" "}
                  {data.totalElementos === 1 ? "jogo" : "jogos"}
                </p>
                {!data.totalElementos && (
                  <article className="empty">
                    <Scene />
                    <Joystick size={40} />
                    <h3>
                      {Object.values(filters).some(Boolean)
                        ? "Nenhum jogo encontrado"
                        : "Sua biblioteca começa aqui"}
                    </h3>
                    <p>
                      {Object.values(filters).some(Boolean)
                        ? "Experimente outros filtros."
                        : "Busque um jogo ou cadastre seu primeiro título."}
                    </p>
                  </article>
                )}
                <div className="grid">
                  {data.conteudo.map((g) => (
                    <article className="card" key={g.id}>
                      <button className="open" onClick={() => setEdit(g)}>
                        <div className="cover">
                          <Scene />
                          {g.capaUrl && (
                            <img
                              src={g.capaUrl}
                              alt=""
                              referrerPolicy="no-referrer"
                              onError={(e) => (e.currentTarget.hidden = true)}
                            />
                          )}
                          <small>
                            {g.status ? statuses[g.status] : "Sem status"}
                          </small>
                        </div>
                        <h3>{g.nome}</h3>
                        <p>{g.plataforma || "Sem plataforma"}</p>
                        <div className="line">
                          <Clock3 />
                          {number(g.horasJogadas)} h <Star />
                          {g.notaPessoal == null
                            ? "—"
                            : g.notaPessoal + " / 10"}
                        </div>
                      </button>
                      <button
                        aria-label={"Favoritar " + g.nome}
                        aria-pressed={!!g.favorito}
                        className="heart"
                        onClick={() => fav(g)}
                      >
                        <Heart />
                      </button>
                    </article>
                  ))}
                </div>
                {data.totalPaginas > 1 && (
                  <footer>
                    <button
                      disabled={!page}
                      aria-label="Anterior"
                      onClick={() => setPage(page - 1)}
                    >
                      <ChevronLeft />
                    </button>{" "}
                    {page + 1} / {data.totalPaginas}{" "}
                    <button
                      disabled={page + 1 >= data.totalPaginas}
                      aria-label="Próxima"
                      onClick={() => setPage(page + 1)}
                    >
                      <ChevronRight />
                    </button>
                  </footer>
                )}
              </>
            )}
          </>
        )}
        {!error && !(dash ? stats : data) && <p role="status">Carregando…</p>}
      </main>
      {edit !== undefined && (
        <Editor target={edit} close={() => setEdit(undefined)} saved={reload} />
      )}
    </>
  );
}
createRoot(document.getElementById("root")!).render(
  sessionStorage.getItem("jwt") ? <App /> : <Auth />,
);
