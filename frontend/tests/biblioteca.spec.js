import { test, expect } from "@playwright/test";

test("biblioteca pessoal no desktop e celular", async ({ page }) => {
  page.on("pageerror", (e) => console.error(e.message));
  const button = (name) => page.getByRole("button", { name, exact: true });
  const width = () =>
    page.evaluate(() => document.documentElement.scrollWidth <= innerWidth);
  await page.goto("/");
  await page.getByText("Boas-vindas!").waitFor();
  await page.screenshot({ path: "test-results/login.png" });
  await button("Criar conta").click();
  const email = "jogador" + Date.now() + "@example.org";
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("exemplo-testes");
  await button("Criar conta").click();
  await button("Adicionar jogo").click();
  await expect(button("Cadastrar manualmente")).toHaveCount(0);
  await expect(button("Buscar")).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByLabel("Nome do jogo")).toBeVisible();
  await expect(page.getByText(/RAWG/i)).toHaveCount(0);
  await expect(button("Salvar")).toHaveCount(0);
  await button("Cadastrar").click();
  await expect(button("Pesquisar")).toHaveCount(0);
  await page.getByLabel("Nome", { exact: true }).fill("Aventura");
  await button("Buscar").click();
  await page.getByLabel("Nome do jogo").fill("Busca de teste");
  await button("Cadastrar").click();
  await expect(page.getByLabel("Nome", { exact: true })).toHaveValue(
    "Aventura",
  );
  await page.getByLabel("Gênero").fill("RPG");
  await expect(page.getByLabel("URL da capa")).toHaveCount(0);
  await page
    .getByRole("combobox", { name: "Plataforma", exact: true })
    .selectOption("PC");
  await button("Salvar").click();
  await page.getByText("Aventura", { exact: true }).click();
  await button("Progresso").click();
  const total = page.getByLabel("Total de horas jogadas");
  await expect(total).toHaveValue("0");
  await total.fill("1.5");
  await button("Salvar").click();
  await expect(
    page
      .getByText("Jogando", { exact: true })
      .filter({ visible: true })
      .first(),
  ).toBeVisible();
  await page.getByText("Aventura", { exact: true }).click();
  await expect(
    page.getByRole("combobox", { name: "Plataforma", exact: true }),
  ).toHaveValue("PC");
  await button("Progresso").click();
  await expect(total).toHaveValue("1.5");
  await total.fill("2.5");
  await button("Salvar").click();
  await expect(page.locator(".line")).toContainText("2,5 h");
  await page.getByText("Aventura", { exact: true }).click();
  await button("Avaliação").click();
  const nota = page.getByRole("combobox", { name: "Nota", exact: true });
  await nota.selectOption("0");
  await button("Salvar").click();
  await expect(page.locator(".line")).toContainText("0 / 10");
  await page.getByText("Aventura", { exact: true }).click();
  await button("Avaliação").click();
  await expect(nota).toHaveValue("0");
  await expect(nota.locator("option")).toHaveText(
    Array.from({ length: 11 }, (_, n) => String(n)),
  );
  await nota.selectOption("9");
  await button("Salvar").click();
  await expect(page.locator(".line")).toContainText("9 / 10");
  await button("Favoritar Aventura").click();
  await expect(button("Favoritar Aventura")).toHaveAttribute(
    "aria-pressed",
    "true",
  );
  await page.setViewportSize({ width: 375, height: 812 });
  expect(await width()).toBeTruthy();
  await button("Dashboard").click();
  await expect(page.getByText("2,5", { exact: true })).toBeVisible();
  await expect(page.getByText("9 / 10", { exact: true })).toBeVisible();
  await expect(page.getByText("RPG")).toBeVisible();
  expect(await width()).toBeTruthy();
  await button("Sair").click();
  await page.getByLabel("E-mail").fill(email);
  await page.getByLabel("Senha", { exact: true }).fill("exemplo-testes");
  await button("Entrar").click();
  await page.getByText("Aventura", { exact: true }).click();
  await button("Excluir").click();
  await button("Confirmar exclusão").click();
  await expect(page.getByText("Sua biblioteca começa aqui")).toBeVisible();
});

test("seleciona uma única plataforma de um jogo multiplataforma", async ({
  page,
}) => {
  const dados = {
    email: `multi${Date.now()}@example.org`,
    senha: "exemplo-testes",
  };
  await page.request.post("/api/auth/cadastro", { data: dados });
  const login = await page.request.post("/api/auth/login", { data: dados });
  const { token } = await login.json();
  const headers = { Authorization: "Bearer " + token };
  const cadastro = await page.request.post("/api/jogos", {
    headers,
    data: { nome: "Viagem", plataforma: "PC, PlayStation 5, Dreamcast, PC" },
  });
  const { id } = await cadastro.json();
  await page.addInitScript((jwt) => sessionStorage.setItem("jwt", jwt), token);
  await page.goto("/");
  await page.getByText("Viagem", { exact: true }).click();
  const menu = page.getByRole("combobox", { name: "Plataforma", exact: true });
  await expect(menu).toHaveValue("");
  await expect(menu.locator("option").filter({ hasText: /,/ })).toHaveCount(0);
  await expect(menu.locator('option[value="PC"]')).toHaveCount(1);
  const button = (name) => page.getByRole("button", { name, exact: true });
  const writes = [];
  page.on("request", (req) => {
    if (req.url().includes("/api/jogos/") && req.method() !== "GET")
      writes.push(req.method());
  });
  await menu.selectOption("Dreamcast");
  await page.getByLabel("Favorito", { exact: true }).check();
  await button("Progresso").click();
  const horas = page.getByLabel("Total de horas jogadas");
  await horas.fill("12.5");
  await button("Datas").click();
  await page.getByLabel("Início").fill("2024-05-01");
  await button("Avaliação").click();
  await page.getByRole("combobox", { name: "Nota" }).selectOption("8");
  await page.getByLabel("Comentário").fill("Muito bom!");
  await button("Buscar").click();
  await button("Cadastro").click();
  await expect(menu).toHaveValue("Dreamcast");
  await expect(page.getByLabel("Favorito", { exact: true })).toBeChecked();
  await button("Progresso").click();
  await expect(horas).toHaveValue("12.5");
  expect(writes).toEqual([]);
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.locator(".card p")).toHaveText("Dreamcast");
  const jogo = await page.request.get(`/api/jogos/${id}`, { headers });
  expect(await jogo.json()).toMatchObject({
    plataforma: "Dreamcast",
    favorito: true,
    horasJogadas: 12.5,
    dataInicio: "2024-05-01",
    notaPessoal: 8,
    comentario: "Muito bom!",
    status: "JOGANDO",
  });
  expect(writes).toEqual(["PUT"]);
  await page.getByText("Viagem", { exact: true }).click();
  await button("Avaliação").click();
  await expect(page.getByLabel("Comentário")).toHaveValue("Muito bom!");
});

test("jogo vinculado oferece apenas as plataformas do título mesmo após salvar", async ({
  page,
}) => {
  const data = {
    email: `catalogo${Date.now()}@example.org`,
    senha: "exemplo-testes",
  };
  await page.request.post("/api/auth/cadastro", { data });
  const login = await page.request.post("/api/auth/login", { data });
  const { token } = await login.json();
  await page.request.post("/api/jogos", {
    headers: { Authorization: "Bearer " + token },
    data: { nome: "Nebulosa", rawgId: 123, plataforma: "PC, Nintendo Switch" },
  });
  await page.route("**/api/rawg/jogos/123", (route) =>
    route.fulfill({
      json: { plataformas: "PC, Nintendo Switch, PC" },
    }),
  );
  await page.addInitScript((jwt) => sessionStorage.setItem("jwt", jwt), token);
  await page.goto("/");
  const card = page.getByText("Nebulosa", { exact: true });
  const menu = page.getByRole("combobox", { name: "Plataforma", exact: true });
  const opcoes = ["Selecione", "PC", "Nintendo Switch"];
  await card.click();
  await expect(menu.locator("option")).toHaveText(opcoes);
  await menu.selectOption("Nintendo Switch");
  await page.getByRole("button", { name: "Salvar" }).click();
  await expect(page.locator(".card p")).toHaveText("Nintendo Switch");
  await card.click();
  await expect(menu.locator("option")).toHaveText(opcoes);
  await expect(menu).toHaveValue("Nintendo Switch");
});
