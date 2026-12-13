import { test, expect } from '@playwright/test';
import { wallCells, validation, type ModelElement } from '../../src/domain/bim/modelGeometry';
import * as topology from '../../src/domain/bim/planTopology';
import * as rooms from '../../src/domain/bim/planRooms';
import { parseBankCsv } from '../../src/application/management/bankCsv';
import { wallRectangles } from '../../src/services/wallRecognition';
import { applyOpeningSuggestions, suggestOpenings } from '../../src/services/wallRecognitionCore';
import { transformElement } from '../../src/domain/bim/modelTransform';
import { diagnoseGeometry } from '../../src/domain/bim/modelDiagnostics';
import type { ModelDraft } from '../../src/domain/bim/modelGeometry';
import * as THREE from 'three';

// API fixtures exercise browser states; database/auth behavior is covered by the
// Spring integration suite, using isolated H2 records, never operational data.
const session = {
  nome: 'Usuário de teste',
  email: 'usuario@test.invalid',
  perfil: 'SUPER_ADMIN',
  empresa: {
    nomeFantasia: 'Empresa de teste',
    razaoSocial: 'Empresa de teste',
    cnpj: '00000000000000',
  },
};
test.beforeEach(async ({ page }) => {
  await page.route('**/api/v1/privacidade/preferencias', route =>
    route.fulfill({ json: { aceitou: true, marketing: false, versao: '2026-12-06' } }),
  );
  await page.route('**/api/v1/auth/configuracao', (route) =>
    route.fulfill({ json: { googleClientId: '', emailRecovery: false } }),
  );
  await page.route('**/api/v1/workspace/minhas-sessoes/sair', (route) =>
    route.fulfill({ status: 204 }),
  );
  await page.route('**/api/v1/instalacao', (route) =>
    route.fulfill({ json: { necessaria: false } }),
  );
});
async function authenticated(page: import('@playwright/test').Page) {
  await page.addInitScript(() => sessionStorage.setItem('obra360_access_token', 'test-token'));
  await page.route('**/api/v1/workspace/sessao', (route) => route.fulfill({ json: session }));
}

test('team chat loads and sends messages through the workspace API', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/chat/contatos', (route) =>
    route.fulfill({ json: [{ id: 7, nome: 'Contato de teste', perfil: 'ENGENHEIRO' }] }),
  );
  await page.route('**/api/v1/workspace/chat/mensagens?usuarioId=7', (route) =>
    route.fulfill({ json: [] }),
  );
  await page.route('**/api/v1/workspace/chat/conversas/7/lidas', (route) =>
    route.fulfill({ status: 204 }),
  );
  await page.route('**/api/v1/workspace/chat/mensagens', (route) =>
    route.fulfill({ status: 201, json: { id: 1 } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Mensagens da equipe', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Mensagens da equipe' })).toBeVisible();
  const draft = page.getByPlaceholder('Escreva uma mensagem');
  await draft.fill('Mensagem de teste');
  const sent = page.waitForRequest((request) =>
    request.method() === 'POST' && new URL(request.url()).pathname.endsWith('/chat/mensagens'),
  );
  await page.getByRole('button', { name: 'Enviar', exact: true }).click();
  expect((await sent).postDataJSON()).toEqual({ destinatarioId: 7, conteudo: 'Mensagem de teste' });
  await expect(draft).toHaveValue('');
});

for (const [resource, menu, action, record] of [
  ['projetos', 'Projetos', 'Arquivar obra', { id: 91, nome: 'Obra sem vínculos' }],
  ['equipes', 'Equipes', 'Arquivar equipe', { id: 91, nomeEquipe: 'Equipe sem vínculos' }],
  [
    'fornecedores',
    'Fornecedores',
    'Arquivar fornecedor',
    { id: 91, razaoSocial: 'Fornecedor sem vínculos' },
  ],
] as const) {
  test(`${action} requires the name and sends an explicit archive request`, async ({ page }) => {
    await authenticated(page);
    let removed = false;
    await page.route('**/api/v1/workspace/registros/**', (route) =>
      route.fulfill({
        json: {
          items:
            route.request().url().includes(`/registros/${resource}?`) && !removed ? [record] : [],
          total: removed ? 0 : 1,
          page: 0,
          size: 25,
        },
      }),
    );
    await page.route(`**/api/v1/workspace/${resource}/91/arquivar`, (route) => {
      expect(route.request().method()).toBe('POST');
      expect(route.request().postDataJSON()).toEqual({ confirmacao: Object.values(record)[1] });
      removed = true;
      return route.fulfill({ status: 204 });
    });
    await page.goto('/');
    await page.getByRole('button', { name: menu, exact: true }).click();
    await page.getByRole('button', { name: action, exact: true }).click();
    await page.getByLabel('Nome do cadastro para confirmar', { exact: true }).fill('Nome errado');
    await page.getByRole('button', { name: 'Confirmar arquivamento', exact: true }).click();
    expect(removed).toBe(false);
    await expect(page.getByRole('dialog')).toBeVisible();
    await page
      .getByLabel('Nome do cadastro para confirmar', { exact: true })
      .fill(String(Object.values(record)[1]));
    await page.getByRole('button', { name: 'Confirmar arquivamento', exact: true }).click();
    await expect(page.getByRole('dialog')).toHaveCount(0);
    expect(removed).toBe(true);
  });
}

test('archived workspace restores records and requires an exact name before permanent deletion', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }));
  let items = [{ id: 10, nome: 'Obra para restaurar' }, { id: 11, nome: 'Obra para excluir' }];
  let deletions = 0;
  const endpoint = '**/api/v1/workspace/arquivados/projetos';
  await page.route(`${endpoint}?*`, (route) => route.fulfill({ json: { items, hasNext: false } }));
  await page.route(`${endpoint}/10/restaurar`, (route) => {
    expect(route.request().method()).toBe('POST');
    items = items.filter(({ id }) => id !== 10);
    return route.fulfill({ status: 204 });
  });
  await page.route(`${endpoint}/11`, (route) => {
    expect(route.request().method()).toBe('DELETE');
    expect(route.request().postDataJSON()).toEqual({ nome: 'Obra para excluir' });
    deletions += 1;
    items = items.filter(({ id }) => id !== 11);
    return route.fulfill({ status: 204 });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Arquivados', exact: true }).click();
  const restore = page.getByRole('row', { name: /Obra para restaurar/ });
  await restore.getByRole('button', { name: 'Desarquivar' }).click();
  await expect(restore).toHaveCount(0);
  const remove = page.getByRole('row', { name: /Obra para excluir/ })
    .getByRole('button', { name: 'Excluir permanentemente' });
  page.once('dialog', (dialog) => dialog.accept('Nome errado'));
  await remove.click();
  expect(deletions).toBe(0);
  page.once('dialog', (dialog) => dialog.accept('Obra para excluir'));
  await remove.click();
  await expect(page.getByText('Nenhum registro arquivado nesta categoria.')).toBeVisible();
  expect(deletions).toBe(1);
});

test('archive rejection keeps the dialog and displays the server reason', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({
      json: { items: [{ id: 92, nome: 'Obra vinculada' }], total: 1, page: 0, size: 25 },
    }),
  );
  await page.route('**/api/v1/workspace/projetos/92/arquivar', (route) =>
    route.fulfill({ status: 409, json: { detail: 'O arquivamento está indisponível.' } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Projetos', exact: true }).click();
  await page.getByRole('button', { name: 'Arquivar obra', exact: true }).click();
  await page.getByLabel('Nome do cadastro para confirmar', { exact: true }).fill('Obra vinculada');
  await page.getByRole('button', { name: 'Confirmar arquivamento', exact: true }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await expect(page.getByText('O arquivamento está indisponível.', { exact: true })).toBeVisible();
});

test('engineer cannot archive a project', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'ENGENHEIRO' } }),
  );
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({
      json: { items: [{ id: 93, nome: 'Obra protegida' }], total: 1, page: 0, size: 25 },
    }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Projetos', exact: true }).click();
  await expect(page.getByText('Obra protegida', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Arquivar obra', exact: true })).toHaveCount(0);
});

for (const width of [375, 1280]) {
  test(`project details show links and paginate without overflowing at ${width}px`, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height: 850 });
    await authenticated(page);
    await page.route('**/api/v1/workspace/registros/**', (route) =>
      route.fulfill({
        json: { items: [{ id: 1, nome: 'Obra detalhada' }], total: 1, page: 0, size: 25 },
      }),
    );
    const projectDetails = {
      registro: { id: 1, nome: 'Obra detalhada', areaTotalM2: 200, vgvEstimado: 500000 },
      indicadores: [
        {
          label: 'Engenheiro responsável',
          value: 'Engenheira Ana',
          type: 'text',
          note: 'Responsável cadastrado na obra.',
        },
        {
          label: 'Evolução do cronograma',
          value: 45,
          type: 'percent',
          note: 'Média simples das etapas cadastradas.',
        },
      ],
      secoes: [
        {
          key: 'equipes',
          title: 'Equipes e encarregados',
          resource: 'equipes',
          columns: [
            { label: 'ID', type: 'text' },
            { label: 'Equipe', type: 'text' },
            { label: 'Encarregado', type: 'text' },
          ],
          rows: [[10, 'Equipe estrutura', 'Encarregado Paulo']],
          total: 11,
          page: 0,
        },
      ],
    };
    await page.route('**/api/v1/workspace/detalhes/**', (route) => {
      if (route.request().url().includes('/equipes/10'))
        return route.fulfill({
          json: {
            registro: { id: 10, nomeEquipe: 'Equipe estrutura' },
            indicadores: [],
            secoes: [
              {
                key: 'membros',
                title: 'Membros alocados (RH)',
                resource: '',
                columns: [
                  { label: 'ID', type: 'text' },
                  { label: 'Nome', type: 'text' },
                ],
                rows: [[21, 'Funcionário Bruno']],
                total: 1,
                page: 0,
              },
            ],
          },
        });
      if (route.request().url().includes('page=1'))
        return route.fulfill({
          json: {
            ...projectDetails,
            secoes: [
              {
                ...projectDetails.secoes[0],
                rows: [[11, 'Equipe acabamento', 'Encarregada Maria']],
                page: 1,
              },
            ],
          },
        });
      return route.fulfill({ json: projectDetails });
    });
    await page.goto('/');
    if (width < 600) await page.getByRole('button', { name: /menu/i }).first().click();
    await page.getByRole('button', { name: 'Projetos', exact: true }).click();
    await page.getByRole('button', { name: 'Obra detalhada', exact: true }).click();
    const dialog = page.getByRole('dialog');
    await expect(dialog.getByText('Engenheira Ana', { exact: true })).toBeVisible();
    await expect(
      dialog.getByRole('progressbar', { name: 'Evolução do cronograma' }),
    ).toHaveAttribute('value', '45');
    await expect(dialog.getByText('Encarregado Paulo', { exact: true })).toBeVisible();
    await dialog.getByRole('button', { name: 'Ver detalhes', exact: true }).click();
    await expect(dialog.getByText('Funcionário Bruno', { exact: true })).toBeVisible();
    await dialog.getByRole('button', { name: 'Voltar ao cadastro anterior' }).click();
    await dialog.getByRole('button', { name: 'Próxima', exact: true }).click();
    await expect(dialog.getByText('Equipe acabamento', { exact: true })).toBeVisible();
    expect(
      await dialog.evaluate((element) => element.getBoundingClientRect().right <= innerWidth),
    ).toBe(true);
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(
      true,
    );
    await page.screenshot({ path: `scratch/details-${width}.png` });
    await dialog.getByRole('button', { name: 'Fechar detalhes' }).click();
    await expect(dialog).toHaveCount(0);
  });
}

test('bank CSV preserves identifiers, signs and quoted descriptions and rejects malformed amounts', () => {
  expect(
    parseBankCsv(
      'identificador;data;descricao;valor\n001;2026-11-15;"Pagamento; material";-100,50\n',
    ),
  ).toEqual([
    { identificador: '001', data: '2026-11-15', descricao: 'Pagamento; material', valor: -100.5 },
  ]);
  expect(() =>
    parseBankCsv('identificador;data;descricao;valor\n1;2026-11-15;Teste;1.000,50'),
  ).toThrow();
  expect(() => parseBankCsv('identificador;data;descricao;valor\n"campo incompleto')).toThrow();
});
test('wall recognition suggests calibrated solid walls without interpreting labels or colors as walls', () => {
  const width = 200,
    height = 200,
    pixels = new Uint8ClampedArray(width * height * 4).fill(255);
  function rect(x: number, y: number, w: number, h: number, rgb: number[]) {
    for (let j = y; j < y + h; j++)
      for (let i = x; i < x + w; i++) {
        const k = (j * width + i) * 4;
        pixels[k] = rgb[0];
        pixels[k + 1] = rgb[1];
        pixels[k + 2] = rgb[2];
      }
  }
  rect(20, 20, 160, 4, [100, 100, 100]);
  rect(30, 50, 4, 130, [100, 100, 100]);
  rect(60, 70, 80, 30, [0, 255, 255]);
  rect(70, 130, 4, 4, [0, 0, 0]);
  const walls = wallRectangles(pixels, width, height, {
    url: '',
    x: 0,
    z: 0,
    width: 10,
    height: 10,
  });
  expect(walls).toHaveLength(2);
  expect(walls.map((w) => w.rotacao).sort()).toEqual([0, 90]);
  expect(walls[0].largura).toBe(8);
  expect(walls[0].profundidade).toBeCloseTo(0.2);
  expect(() =>
    wallRectangles(pixels, width, height, { url: '', x: 0, z: 0, width: 0, height: 10 }),
  ).toThrow();
});
function geometryWall(id: string, values: Partial<ModelElement> = {}): ModelElement {
  return {
    id,
    pavimentoId: 'floor-a',
    tipo: 'PAREDE',
    nome: id,
    x: 0,
    z: 0,
    base: 0,
    largura: 4,
    profundidade: 0.2,
    altura: 2.8,
    rotacao: 0,
    cor: '#aaaaaa',
    paredeId: null,
    deslocamento: 0,
    ...values,
  };
}
function geometryDraft(elements: ModelElement[]): ModelDraft {
  return {
    nome: 'Modelo de ensaio',
    documento: {
      schemaVersao: 1,
      pavimentos: [{ id: 'floor-a', nome: 'Térreo', cota: 0, altura: 3.2 }],
      elementos: elements,
    },
  };
}
test('3D transformations preserve connected topology, openings and the original draft', () => {
  const draft = geometryDraft([
    geometryWall('wall-a'),
    geometryWall('wall-b', { x: 2, z: -2, rotacao: 90 }),
    geometryWall('door', { tipo: 'PORTA', paredeId: 'wall-a', largura: 0.9, altura: 2.1 }),
  ]);
  topology.connectWalls(draft.documento, 'floor-a');
  const original = JSON.stringify(draft);
  const next = transformElement(draft, 'wall-a', {
    x: 1,
    y: 0,
    z: 1,
    rotation: 0,
    scaleX: 1,
    scaleY: 1,
    scaleZ: 1,
  });
  expect(JSON.stringify(draft)).toBe(original);
  expect(validation(next)).toBeNull();
  expect(topology.wallEnds(next.documento.elementos[0])[1]).toEqual(
    topology.wallEnds(next.documento.elementos[1])[0],
  );
  expect(next.documento.elementos.find((e) => e.id === 'door')!.paredeId).toBe('wall-a');
  expect(() =>
    transformElement(draft, 'wall-a', {
      x: 0,
      y: 0,
      z: 0,
      rotation: 0,
      scaleX: 0.1,
      scaleY: 1,
      scaleZ: 1,
    }),
  ).toThrow(/abertura/i);
  expect(JSON.stringify(draft)).toBe(original);
});
test('3D opening movement projects onto its wall and enforces height and positive dimensions', () => {
  const draft = geometryDraft([
    geometryWall('wall', { rotacao: 90 }),
    geometryWall('window', { tipo: 'JANELA', paredeId: 'wall', base: 1, largura: 1, altura: 1.2 }),
  ]);
  const change = { x: 5, y: 1, z: -0.5, rotation: 0, scaleX: 1, scaleY: 1, scaleZ: 1 };
  const moved = transformElement(draft, 'window', change).documento.elementos[1];
  expect(moved.deslocamento).toBe(0.5);
  expect(moved.base).toBe(1);
  expect(() => transformElement(draft, 'window', { ...change, y: 2.5 })).toThrow(/abertura/i);
  expect(() => transformElement(draft, 'window', { ...change, scaleX: -1 })).toThrow(/positiva/);
  expect(() => transformElement(draft, 'window', { ...change, x: NaN })).toThrow(/finitas/);
});
test('geometry diagnostics distinguish collisions from touching corners and separated floors', () => {
  const a = geometryWall('a'),
    b = geometryWall('b', { x: 2, z: -2, rotacao: 90 });
  expect(
    diagnoseGeometry(geometryDraft([a, b]).documento).issues.filter(
      (i) => i.kind === 'SOBREPOSICAO',
    ),
  ).toHaveLength(0);
  const tee = geometryDraft([a, geometryWall('tee', { x: 0, z: -2, rotacao: 90 })]);
  expect(
    diagnoseGeometry(tee.documento).issues.filter((i) => i.kind === 'SOBREPOSICAO'),
  ).toHaveLength(0);
  const duplicate = diagnoseGeometry(geometryDraft([a, geometryWall('duplicate')]).documento);
  expect(duplicate.issues.some((i) => i.kind === 'SOBREPOSICAO')).toBe(true);
  expect(
    diagnoseGeometry(
      geometryDraft([a, geometryWall('cross', { rotacao: 37 })]).documento,
    ).issues.some((i) => i.kind === 'SOBREPOSICAO'),
  ).toBe(true);
  const two = geometryDraft([a, geometryWall('up', { pavimentoId: 'upper' })]);
  two.documento.pavimentos.push({ id: 'upper', nome: 'Superior', cota: 4, altura: 3 });
  expect(
    diagnoseGeometry(two.documento).issues.filter((i) => i.kind === 'SOBREPOSICAO'),
  ).toHaveLength(0);
  two.documento.pavimentos[1].cota = 2;
  expect(diagnoseGeometry(two.documento).issues.some((i) => i.kind === 'PAVIMENTO')).toBe(true);
});
test('geometry diagnostics bound dense model analysis and leave elements unchanged', () => {
  const doc = geometryDraft(
    Array.from({ length: 800 }, (_, i) =>
      geometryWall(`p${i}`, { tipo: 'PILAR', largura: 0.3, profundidade: 0.3 }),
    ),
  ).documento;
  const original = JSON.stringify(doc),
    result = diagnoseGeometry(doc);
  expect(result.limited).toBe(true);
  expect(result.issues.length).toBe(100);
  expect(result.comparisons).toBeLessThan(250010);
  expect(JSON.stringify(doc)).toBe(original);
});
for (const dimensions of [
  [10, 10],
  [12, 8],
])
  test(`recognition measures a diagonal solid wall in calibrated world coordinates ${dimensions.join('x')}`, () => {
    const width = 240,
      height = 240,
      pixels = new Uint8ClampedArray(width * height * 4).fill(255),
      angle = (37 * Math.PI) / 180;
    for (let y = 0; y < height; y++)
      for (let x = 0; x < width; x++) {
        const wx = ((x + 0.5) * dimensions[0]) / width - dimensions[0] / 2,
          wz = ((y + 0.5) * dimensions[1]) / height - dimensions[1] / 2;
        if (
          Math.abs(wx * Math.cos(angle) - wz * Math.sin(angle)) < 3 &&
          Math.abs(wx * Math.sin(angle) + wz * Math.cos(angle)) < 0.1
        ) {
          const i = (y * width + x) * 4;
          pixels[i] = pixels[i + 1] = pixels[i + 2] = 80;
        }
      }
    const walls = wallRectangles(pixels, width, height, {
      url: '',
      x: 0,
      z: 0,
      width: dimensions[0],
      height: dimensions[1],
    });
    expect(walls).toHaveLength(1);
    expect(walls[0].rotacao).toBeCloseTo(37, 0);
    expect(walls[0].largura).toBeCloseTo(6, 0);
    expect(walls[0].profundidade).toBeLessThan(0.32);
  });
test('possible gaps require explicit classification and cannot reuse wall segments', () => {
  const walls = [
    geometryWall('left', { x: -1.5, largura: 2 }),
    geometryWall('right', { x: 1.5, largura: 2 }),
  ];
  const [gap] = suggestOpenings(walls);
  expect(gap.gap).toBe(1);
  expect(applyOpeningSuggestions(walls, {})).toHaveLength(2);
  for (const tipo of ['PORTA', 'JANELA'] as const) {
    const elements = applyOpeningSuggestions(walls, { [gap.id]: tipo });
    expect(elements).toHaveLength(2);
    expect(elements[0].largura).toBe(5);
    expect(elements[1].tipo).toBe(tipo);
    expect(elements[1].paredeId).toBe(elements[0].id);
    expect(validation(geometryDraft(elements))).toBeNull();
  }
  expect(() => applyOpeningSuggestions([walls[0]], { [gap.id]: 'PORTA' })).toThrow(/selecionadas/);
  const chain = [
    geometryWall('a', { x: -3, largura: 2 }),
    geometryWall('b', { largura: 2 }),
    geometryWall('c', { x: 3, largura: 2 }),
  ];
  const gaps = suggestOpenings(chain);
  expect(() =>
    applyOpeningSuggestions(chain, Object.fromEntries(gaps.map((g) => [g.id, 'PORTA']))),
  ).toThrow(/mais de um vão/);
});

test('financial screen creates a budget tied to the selected project and refreshes the summary', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/projetos**', (route) =>
    route.fulfill({ json: [{ id: 7, nome: 'Obra financeira' }] }),
  );
  let saved = false;
  await page.route('**/api/v1/workspace/gestao/**', (route) => {
    if (route.request().method() === 'POST') {
      expect(route.request().postDataJSON().projetoObraId).toBe(7);
      expect(Number(route.request().postDataJSON().valorAprovado)).toBe(50000);
      saved = true;
      return route.fulfill({ status: 201, json: { id: 1 } });
    }
    if (route.request().url().includes('/resumo/'))
      return route.fulfill({
        json: {
          investimentoAprovado: null,
          despesasComprometidas: 0,
          pagamentosRegistrados: 0,
          saldoPagar: 0,
          receitasPrevistas: 0,
          recebimentosRegistrados: 0,
          saldoReceber: 0,
          saldoOrcamento: null,
        },
      });
    return route.fulfill({
      json: {
        items: saved
          ? [
              {
                id: 1,
                revisao: 1,
                versao: 0,
                valorAprovado: 50000,
                situacao: 'RASCUNHO',
                justificativa: 'Investimento previsto conferido',
              },
            ]
          : [],
        total: saved ? 1 : 0,
        page: 0,
      },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Orçamento e financeiro', exact: true }).click();
  await page.getByLabel('Obra da gestão', { exact: true }).selectOption('7');
  await page.getByRole('button', { name: 'Novo orçamento', exact: true }).click();
  await page.getByLabel('Investimento previsto (R$)', { exact: true }).fill('50000');
  await page
    .getByLabel('Justificativa da revisão', { exact: true })
    .fill('Investimento previsto conferido');
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Aprovar orçamento', exact: true })).toBeVisible();
  expect(saved).toBe(true);
});
test('purchase order form sends multiple materials and prices from the selected project', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/**', (route) =>
    route.fulfill({
      json: route.request().url().includes('/estoque?')
        ? [
            { id: 11, nome: 'Cimento' },
            { id: 12, nome: 'Areia' },
          ]
        : [{ id: 7, nome: 'Cadastro teste' }],
    }),
  );
  let body: any;
  await page.route('**/api/v1/workspace/gestao/**', (route) => {
    if (route.request().method() === 'POST') {
      body = route.request().postDataJSON();
      return route.fulfill({ status: 201, json: { id: 1 } });
    }
    return route.fulfill({
      json: route.request().url().includes('/resumo/') ? {} : { items: [], total: 0, page: 0 },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Pedidos de materiais', exact: true }).click();
  await page.getByLabel('Obra da gestão', { exact: true }).selectOption('7');
  await page.getByRole('button', { name: 'Novo pedido de materiais', exact: true }).click();
  await page.getByLabel('Fornecedor do pedido', { exact: true }).selectOption('7');
  await page.getByLabel('Referência da proposta comercial', { exact: true }).fill('PROPOSTA-001');
  await page
    .getByLabel('Justificativa do pedido', { exact: true })
    .fill('Reposição de dois materiais conferidos');
  await page.getByLabel('Vencimento do compromisso', { exact: true }).fill('2099-12-31');
  await page.getByLabel('Material 1', { exact: true }).selectOption('11');
  await page.getByLabel('Quantidade 1', { exact: true }).fill('10');
  await page.getByLabel('Preço unitário 1 (R$)', { exact: true }).fill('20');
  await page.getByRole('button', { name: 'Adicionar material ao pedido', exact: true }).click();
  await page.getByLabel('Material 2', { exact: true }).selectOption('12');
  await page.getByLabel('Quantidade 2', { exact: true }).fill('5');
  await page.getByLabel('Preço unitário 2 (R$)', { exact: true }).fill('30');
  await page.getByRole('button', { name: 'Enviar para aprovação', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(body.itens).toEqual([
    { itemEstoqueId: 11, quantidade: 10, valorUnitario: 20 },
    { itemEstoqueId: 12, quantidade: 5, valorUnitario: 30 },
  ]);
  expect(body.projetoObraId).toBe(7);
});

test('financial management and its budget form fit a small phone in both themes', async ({
  page,
}) => {
  await page.setViewportSize({ width: 320, height: 740 });
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/projetos**', (route) =>
    route.fulfill({ json: [{ id: 1, nome: 'Obra responsiva' }] }),
  );
  await page.route('**/api/v1/workspace/gestao/**', (route) =>
    route.fulfill({
      json: route.request().url().includes('/resumo/')
        ? {
            investimentoAprovado: 100000,
            despesasComprometidas: 1000,
            pagamentosRegistrados: 500,
            saldoPagar: 500,
            receitasPrevistas: 10000,
            recebimentosRegistrados: 1000,
            saldoReceber: 9000,
            saldoOrcamento: 99000,
          }
        : {
            items: [
              {
                id: 1,
                revisao: 1,
                valorAprovado: 100000,
                situacao: 'APROVADO',
                justificativa: 'Investimento da obra responsiva',
              },
            ],
            total: 1,
            page: 0,
          },
    }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Menu', exact: true }).click();
  await page.getByRole('button', { name: 'Orçamento e financeiro', exact: true }).click();
  await page.getByLabel('Obra da gestão', { exact: true }).selectOption('1');
  for (const theme of ['light', 'dark']) {
    await page.getByRole('button', { name: 'Tema escuro', exact: true }).click();
    await expect(page.locator('html')).toHaveAttribute('data-obra-theme', theme);
    await expect(
      page.getByRole('heading', { name: 'Investimento aprovado', exact: true }),
    ).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
      320,
    );
    await page.getByRole('button', { name: 'Novo orçamento', exact: true }).click();
    const bounds = await page.getByRole('dialog').boundingBox();
    expect(bounds!.x).toBeGreaterThanOrEqual(0);
    expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(320);
    await page.getByRole('button', { name: 'Cancelar', exact: true }).click();
    await page.screenshot({ path: `scratch/financeiro-${theme}-320.png`, fullPage: true });
  }
});

test('purchase deliveries and returns send only the quantities confirmed by the warehouse', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/projetos**', (route) =>
    route.fulfill({ json: [{ id: 7, nome: 'Obra logística' }] }),
  );
  let received = 0,
    returned = 0,
    version = 0;
  await page.route('**/api/v1/workspace/gestao/**', (route) => {
    const url = new URL(route.request().url());
    if (route.request().method() === 'POST') {
      const body = route.request().postDataJSON();
      expect(body.itens).toEqual([{ itemId: 21, quantidade: version === 0 ? 2 : 1 }]);
      expect(body.versao).toBe(version);
      expect(body.chave).toMatch(/^[0-9a-f-]{36}$/);
      if (url.pathname.endsWith('/receber')) received += 2;
      else returned += 1;
      version++;
      return route.fulfill({ json: { id: version, creditoId: returned ? 9 : null } });
    }
    if (url.pathname.endsWith('/pedidos/10'))
      return route.fulfill({
        json: {
          pedido: {
            id: 10,
            versao: version,
            situacao: returned ? 'DEVOLUCAO' : received ? 'PARCIAL' : 'PEDIDO',
            total: 50,
            tituloId: 5,
            referenciaProposta: 'PROPOSTA',
            justificativa: 'Entrega de material programada',
          },
          fornecedor: 'Fornecedor logístico',
          itens: [[21, 11, 'Cimento', 'un', 5, 10, received, returned]],
          eventos: returned
            ? [
                {
                  id: 1,
                  tipo: 'DEVOLVER',
                  criadoEm: '2026-11-15',
                  observacao: 'Avaria conferida pelo responsável',
                  creditoId: 9,
                },
              ]
            : [],
        },
      });
    return route.fulfill({
      json: url.pathname.includes('/resumo/')
        ? {}
        : {
            items: [
              {
                id: 10,
                versao: version,
                fornecedorB2bId: 7,
                total: 50,
                situacao: 'PEDIDO',
                referenciaProposta: 'PROPOSTA',
              },
            ],
            total: 1,
            page: 0,
          },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Pedidos de materiais', exact: true }).click();
  await page.getByLabel('Obra da gestão', { exact: true }).selectOption('7');
  await page.getByRole('button', { name: 'Ver pedido e entregas', exact: true }).click();
  await page.getByRole('button', { name: 'Registrar entrega', exact: true }).click();
  await page.getByLabel('Quantidade: Cimento', { exact: true }).fill('2');
  await page
    .getByLabel('Documento e justificativa', { exact: true })
    .fill('Primeira entrega conferida no estoque');
  await page.getByRole('button', { name: 'Confirmar entrega', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText('PARCIAL');
  await page.getByRole('button', { name: 'Registrar devolução', exact: true }).click();
  await page.getByLabel('Quantidade: Cimento', { exact: true }).fill('1');
  await page
    .getByLabel('Documento e justificativa', { exact: true })
    .fill('Avaria conferida pelo responsável');
  await page.getByRole('button', { name: 'Confirmar devolução', exact: true }).click();
  await expect(page.getByRole('dialog')).toContainText('Crédito #9');
  expect(received).toBe(2);
  expect(returned).toBe(1);
});

test('accounting handoff remains disabled for legal processing and downloads confirmed closed payroll', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/rh/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith('/preparacao'))
      return route.fulfill({
        json: {
          calculosLegaisAtivos: false,
          envioEsocialAtivo: false,
          funcionariosAtivos: 8,
          preRequisitos: ['Contador e certificado pendentes'],
          observacao: 'Arquivo de conferência, sem envio oficial.',
        },
      });
    if (path.endsWith('/exportar-folha')) {
      expect(route.request().postDataJSON()).toEqual({ folhaId: 12, confirmacao: 'EXPORTAR' });
      return route.fulfill({ contentType: 'text/csv', body: 'matricula;nome\n1;Teste' });
    }
    return route.fulfill({
      json: path.includes('/opcoes/')
        ? [{ id: 12, nome: '2026-11' }]
        : path.includes('/registros/')
          ? { items: [], total: 0 }
          : {},
    });
  });
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Recursos humanos', exact: true }).click();
  await page.getByRole('button', { name: 'Contabilidade e obrigações', exact: true }).click();
  await expect(
    page.getByText('Cálculos legais automáticos: desativados. Envio ao eSocial: desativado.', {
      exact: true,
    }),
  ).toBeVisible();
  await page.getByLabel('Folha para contabilidade', { exact: true }).selectOption('12');
  await page.getByLabel('Digite EXPORTAR para confirmar', { exact: true }).fill('EXPORTAR');
  const downloading = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Baixar CSV da contabilidade', exact: true }).click();
  expect((await downloading).suggestedFilename()).toBe('folha-contabilidade-12.csv');
});

test('quality form sends JSON metadata and the selected photo together', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/**', (route) =>
    route.fulfill({ json: [{ id: 1, nome: 'Registro teste' }] }),
  );
  let uploaded = false;
  await page.route('**/api/v1/workspace/qualidade', (route) => {
    expect(route.request().headers()['content-type']).toContain('multipart/form-data');
    const body = route.request().postDataBuffer()!.toString('utf8');
    expect(body).toContain('name="dados"');
    expect(body).toContain('"grauSeveridade":"ALTA"');
    expect(body).toContain('foto.png');
    uploaded = true;
    return route.fulfill({ status: 201, json: { id: 1 } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Qualidade e segurança', exact: true }).click();
  await page.getByRole('button', { name: 'Nova ocorrência', exact: true }).click();
  await page.getByLabel('Empreendimento', { exact: true }).selectOption('1');
  await page.getByLabel('Responsável', { exact: true }).selectOption('1');
  await page.getByLabel('Título da ocorrência').fill('Ocorrência com foto');
  await page.getByLabel('Norma ou referência').fill('Referência de teste');
  await page.getByLabel('Severidade', { exact: true }).selectOption('ALTA');
  await page
    .getByLabel(/Foto PNG\/JPEG/)
    .setInputFiles({ name: 'foto.png', mimeType: 'image/png', buffer: Buffer.from('fixture') });
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(uploaded).toBe(true);
});

test('local invoice screen records stock entry and shows the updated history', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }));
  const base = '**/api/v1/workspace/notas-fiscais';
  let registered = false;
  const document = () => ({
    id: 7,
    chaveNfe: '35230912345678000195550010000001011234567891',
    numero: 'NF-100',
    fornecedor: 'Fornecedor teste',
    dataEmissao: '2026-11-11',
    valorTotal: 16,
    status: registered ? 'ENTRADA_REGISTRADA' : 'PENDENTE_CONFERENCIA',
    quantidadeItens: 1,
    criadoEm: '2026-11-11T12:00:00Z',
  });
  await page.route(`${base}?*`, (route) =>
    route.fulfill({ json: { items: [document()], total: 1, page: 0, size: 25 } }));
  await page.route(`${base}/7`, (route) => route.fulfill({ json: {
    documento: document(),
    itens: [{ itemEstoqueId: 1, sku: 'CIM-1', nome: 'Cimento', unidadeMedida: 'saco', quantidade: 2, valorUnitario: 8, valorTotal: 16 }],
    eventos: registered ? [{ tipo: 'ENTRADA_REGISTRADA', observacao: 'Itens conferidos', usuario: 'Administrador', criadoEm: '2026-11-11T13:00:00Z' }] : [],
  } }));
  await page.route(`${base}/7/registrar-entrada`, async (route) => {
    expect(route.request().method()).toBe('POST');
    registered = true;
    await route.fulfill({ json: document() });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Notas fiscais', exact: true }).click();
  await page.getByRole('button', { name: 'Detalhes', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'NF-e NF-100' })).toBeVisible();
  page.once('dialog', (dialog) => dialog.accept());
  await page.getByRole('button', { name: 'Registrar entrada', exact: true }).click();
  await expect(page.getByText('Entrada registrada', { exact: true })).toBeVisible();
  await expect(page.getByText('Itens conferidos')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Registrar entrada', exact: true })).toHaveCount(0);
});

test('notifications render untrusted text safely and record reading', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  let read = false;
  await page.route('**/api/v1/workspace/notificacoes**', (route) => {
    if (route.request().method() === 'POST') {
      read = true;
      return route.fulfill({ status: 204 });
    }
    return route.fulfill({
      json: {
        items: [
          {
            id: 7,
            mensagem: '<img src=x onerror=alert(1)>',
            criadoEm: '2026-11-11T12:00:00Z',
            lidoEm: read ? '2026-11-11T13:00:00Z' : null,
          },
        ],
        total: 1,
        naoLidas: read ? 0 : 1,
      },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: /^Notificações(?:, \d+ não lidas)?$/ }).click();
  await expect(page.getByText('<img src=x onerror=alert(1)>', { exact: true })).toBeVisible();
  await expect(page.locator('img[src="x"]')).toHaveCount(0);
  await page.getByRole('button', { name: 'Marcar como lida' }).click();
  await expect(page.getByText('0 não lidas', { exact: true })).toBeVisible();
  expect(read).toBe(true);
});

test('HR shows the generated access only after registration and clears it on close', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'RH' } }),
  );
  let created = false;
  const secret = 'Aa1!SenhaInicialSomenteTeste';
  await page.route('**/api/v1/workspace/rh/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith('/funcionarios') && route.request().method() === 'POST') {
      expect(route.request().postDataJSON().email).toBe('staff@test.invalid');
      expect(route.request().postDataJSON().senhaInicial).toBe(secret);
      created = true;
      return route.fulfill({
        json: {
          id: 7,
          usuarioId: 8,
          acessoInicial: {
            usuarioId: 8,
            email: 'staff@test.invalid',
            perfil: 'COLABORADOR',
          },
        },
      });
    }
    return route.fulfill({
      json: path.includes('/opcoes/')
        ? [{ id: 1, nome: 'Registro teste' }]
        : path.endsWith('/resumo')
          ? {}
          : { items: [], total: 0 },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Cadastrar funcionário', exact: true }).click();
  await page.getByLabel('Matrícula', { exact: true }).fill('RH-TEST');
  await page.getByLabel('Nome completo', { exact: true }).fill('Pessoa de teste');
  await page.getByLabel('CPF (somente dígitos)', { exact: true }).fill('52998224725');
  await page.getByLabel('E-mail', { exact: true }).fill('staff@test.invalid');
  await page.getByLabel('Senha inicial da plataforma', { exact: true }).fill(secret);
  await page.getByLabel('Data de admissão', { exact: true }).fill('2026-01-01');
  await page.getByLabel('Departamento', { exact: true }).selectOption('1');
  await page.getByLabel('Função / cargo', { exact: true }).selectOption('1');
  await page.getByLabel('Salário base / valor contratual (R$)', { exact: true }).fill('2500');
  await page.getByRole('button', { name: 'Salvar RH', exact: true }).click();
  await expect(
    page.getByRole('heading', { name: 'Acesso do funcionário criado', exact: true }),
  ).toBeVisible();
  expect(created).toBe(true);
  await expect(page.getByLabel('Login (e-mail)', { exact: true })).toHaveValue('staff@test.invalid');
  expect(await page.locator('body').innerText()).not.toContain(secret);
  expect(
    await page.evaluate(() => JSON.stringify({ ...localStorage, ...sessionStorage })),
  ).not.toContain(secret);
  await page.getByRole('button', { name: 'Concluir e fechar', exact: true }).click();
  await expect(page.getByLabel('Senha inicial da plataforma', { exact: true })).toHaveCount(0);
});

test('initial password requires a personal password before showing the workspace', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'COLABORADOR', exigeTrocaSenha: true } }),
  );
  await page.route('**/api/v1/workspace/minha-senha', (route) => {
    expect(route.request().postDataJSON()).toEqual({
      senhaAtual: 'SenhaInicialTeste@12345',
      novaSenha: 'SenhaPessoalTeste@12345',
    });
    return route.fulfill({ status: 204 });
  });
  await page.goto('/');
  await expect(
    page.getByRole('heading', { name: 'Troque a senha inicial', exact: true }),
  ).toBeVisible();
  await expect(page.getByRole('navigation', { name: 'Módulos da empresa' })).toHaveCount(0);
  await page.getByLabel('Senha atual', { exact: true }).fill('SenhaInicialTeste@12345');
  await page
    .getByLabel('Nova senha (mínimo de 12 caracteres)', { exact: true })
    .fill('SenhaPessoalTeste@12345');
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Obra360', exact: true })).toBeVisible();
  expect(await page.evaluate(() => sessionStorage.getItem('obra360_access_token'))).toBeNull();
});

test('employee portal has personal records and mobile navigation without management modules', async ({
  page,
}) => {
  await page.setViewportSize({ width: 320, height: 740 });
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'COLABORADOR' } }),
  );
  await page.route('**/api/v1/workspace/colaborador**', (route) => {
    const path = new URL(route.request().url()).pathname;
    return route.fulfill({
      json: path.endsWith('/folhas/99')
        ? {
            competencia: '2026-10',
            situacao: 'FECHADA',
            proventos: 3000,
            descontos: 100,
            liquido: 2900,
            lancamentos: [
              {
                codigo: 'SALARIO',
                descricao: 'Salário informado',
                natureza: 'PROVENTO',
                valor: 3000,
              },
            ],
          }
        : path.endsWith('/folhas')
          ? [{ id: 99, competencia: '2026-10', situacao: 'FECHADA' }]
          : path.endsWith('/ponto')
            ? {
                items: [
                  {
                    id: 1,
                    data: '2026-10-01',
                    entrada: '08:00',
                    saida: '17:00',
                    minutosTrabalhados: 480,
                    situacao: 'APROVADO',
                  },
                ],
                total: 1,
              }
            : {
                nome: 'Colaborador de teste',
                matricula: 'RH-001',
                situacao: 'ATIVO',
                admissao: '2026-01-01',
                departamento: 'Operação',
                cargo: 'Técnico',
                jornadaSemanalMinutos: 2640,
              },
    });
  });
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Meu cadastro', exact: true })).toBeVisible();
  await expect(page.getByLabel('Meus dados funcionais')).toContainText('RH-001');
  await page.getByLabel('Competência do demonstrativo', { exact: true }).selectOption('99');
  await expect(page.getByText('Líquido informado: R$ 2.900,00')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Recursos humanos', exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Menu', exact: true }).click();
  await expect(
    page.getByRole('navigation').getByRole('button', { name: 'Meu cadastro', exact: true }),
  ).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
});

test('work order form sends automatic SLA and material requirement', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/**', (route) =>
    route.fulfill({ json: [{ id: 1, nome: 'Registro de teste' }] }),
  );
  let saved = false;
  await page.route('**/api/v1/workspace/ordens', async (route) => {
    expect(route.request().postDataJSON()).toMatchObject({
      contratoServicoId: '1',
      equipeTrabalhoId: '1',
      prioridade: 'URGENTE',
      exigeMaterial: true,
    });
    expect(route.request().postDataJSON()).not.toHaveProperty('dataLimiteSla');
    saved = true;
    await route.fulfill({ status: 201, json: { id: 1 } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Ordens de serviço', exact: true }).click();
  await page.getByRole('button', { name: 'Nova ordem de serviço', exact: true }).click();
  await page.getByLabel('Contrato', { exact: true }).selectOption('1');
  await page.getByLabel('Equipe', { exact: true }).selectOption('1');
  await page
    .getByLabel('Descrição do serviço', { exact: true })
    .fill('Executar atendimento prioritário');
  await page.getByLabel('Prioridade', { exact: true }).selectOption('URGENTE');
  await page.getByLabel('Exigir consumo de material para concluir').selectOption('true');
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(saved).toBe(true);
});

test('purchase comparison submits selected quote and exposes approval actions', async ({
  page,
}) => {
  await authenticated(page);
  let state = 'COTACAO';
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({
      json: {
        items: new URL(route.request().url()).pathname.endsWith('/compras')
          ? [
              {
                id: 88,
                itemEstoqueId: 1,
                quantidade: 10,
                justificativa: 'Compra para manutenção',
                status: state,
              },
            ]
          : [],
        total: 1,
        page: 0,
        size: 25,
      },
    }),
  );
  await page.route('**/api/v1/workspace/opcoes/propostas-88*', (route) =>
    route.fulfill({
      json: [
        { id: 19, nome: 'Fornecedor A — R$ 50.00 — 3 dias' },
        { id: 20, nome: 'Fornecedor B — R$ 60.00 — 1 dias' },
      ],
    }),
  );
  await page.route('**/api/v1/workspace/compras/88/selecionar', async (route) => {
    expect(route.request().postDataJSON()).toEqual({ cotacaoId: '19' });
    state = 'APROVACAO';
    await route.fulfill({ json: { id: 88, status: state } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Requisições e pedidos', exact: true }).click();
  await page.getByRole('button', { name: 'Comparar e selecionar proposta', exact: true }).click();
  const options = page.getByLabel('Propostas por valor total, fornecedor e prazo', { exact: true });
  await expect(options.getByRole('option')).toHaveCount(3);
  await options.selectOption('19');
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(
    page.getByRole('button', { name: 'Aprovar pela gestão', exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole('button', { name: 'Aprovar pelo financeiro', exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole('button', { name: 'Emitir pedido de compra', exact: true }),
  ).toHaveCount(0);
});

test('the AI assistant requires authorization for each question', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/integracoes', (route) =>
    route.fulfill({ json: { iaConfigurada: true, armazenamento: 'local' } }),
  );
  let requests = 0;
  await page.route('**/api/v1/workspace/integracoes/ia', (route) => {
    requests++;
    expect(route.request().postDataJSON()).toEqual({
      pergunta: 'Prepare uma lista de vistoria.',
      autorizaEnvio: true,
    });
    return route.fulfill({ json: { resposta: 'Confira as instalações.' } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Integrações', exact: true }).click();
  await expect(page.getByText('Chave e modelo configurados')).toBeVisible();
  const question = page.getByRole('textbox', { name: 'Sua pergunta' });
  const consent = page.getByRole('checkbox', { name: /Autorizo enviar/ });
  const send = page.getByRole('button', { name: 'Enviar pergunta' });
  await question.fill('Pergunta anterior.');
  await consent.check();
  await expect(send).toBeEnabled();
  await question.fill('Prepare uma lista de vistoria.');
  await expect(consent).not.toBeChecked();
  await expect(send).toBeDisabled();
  await consent.check();
  await send.click();
  await expect(page.getByText('Confira as instalações.')).toBeVisible();
  await expect(consent).not.toBeChecked();
  await expect(send).toBeDisabled();
  expect(requests).toBe(1);
});

test('HR role opens its restricted workspace and fits a mobile viewport', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.addInitScript(() => sessionStorage.setItem('obra360_access_token', 'test-token'));
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'RH' } }),
  );
  await page.route('**/api/v1/workspace/rh/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    return route.fulfill({
      json: path.includes('/opcoes/')
        ? []
        : path.endsWith('/resumo')
          ? {
              funcionariosAtivos: 0,
              solicitacoesPendentes: 0,
              validadesAte30Dias: 0,
              vagasAbertas: 0,
            }
          : { items: [], total: 0, page: 0, size: 25 },
    });
  });
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Recursos humanos', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Novo usuário', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Integrações', exact: true })).toHaveCount(0);
  await expect(page.getByRole('heading', { name: 'Nenhum registro encontrado' })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
  await page
    .getByRole('navigation', { name: 'Seções de RH' })
    .getByRole('button', { name: 'Férias e afastamentos', exact: true })
    .click();
  await expect(
    page.getByRole('heading', { name: 'Férias e afastamentos', exact: true }),
  ).toBeVisible();
});

test('engineering account does not expose HR navigation', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'ENGENHEIRO' } }),
  );
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Projetos', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Recursos humanos', exact: true })).toHaveCount(0);
});

test('real mode requires login and never shows demonstration records', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Obra360' })).toBeVisible();
  await expect(page.getByLabel('E-mail corporativo')).toHaveValue('');
  await expect(page.getByLabel('Senha', { exact: true })).toHaveValue('');
  await expect(page.getByText('Carlos Silva')).toHaveCount(0);
  await expect(page.locator('canvas')).toHaveCount(0);
});
test('minimal login inherits the saved theme and keeps fields when another tab changes it', async ({
  page,
}) => {
  await page.goto('/');
  await page.getByLabel('E-mail corporativo').fill('theme@test.invalid');
  await page.evaluate(() => {
    localStorage.setItem('obra360_appearance', 'light');
    window.dispatchEvent(
      new StorageEvent('storage', { key: 'obra360_appearance', newValue: 'light' }),
    );
  });
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'light');
  await expect(page.getByLabel('E-mail corporativo')).toHaveValue('theme@test.invalid');
  await expect(page.getByRole('button', { name: 'Tema escuro', exact: true })).toBeVisible();
  await page.reload();
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'light');
  expect(
    await page.locator('.login-card').evaluate((e) => getComputedStyle(e).backgroundColor),
  ).toBe('rgb(255, 255, 255)');
});

test('login theme icon switches on click and keyboard without clearing credentials', async ({
  page,
}) => {
  await page.goto('/');
  const toggle = page.getByRole('button', { name: 'Tema escuro', exact: true });
  await page.getByLabel('E-mail corporativo').fill('theme@test.invalid');
  await page.getByLabel('Senha', { exact: true }).fill('SenhaApenasDeTeste');
  await expect(toggle).toHaveAttribute('title', 'Ativar tema claro');
  await toggle.click();
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'light');
  await expect(toggle).toHaveAttribute('title', 'Ativar tema escuro');
  await expect(page.getByLabel('E-mail corporativo')).toHaveValue('theme@test.invalid');
  await expect(page.getByLabel('Senha', { exact: true })).toHaveValue('SenhaApenasDeTeste');
  await toggle.press('Enter');
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'dark');
  await page.reload();
  await expect(toggle).toHaveAttribute('aria-pressed', 'true');
});

test('minimal login follows the system theme when that preference was saved', async ({ page }) => {
  await page.emulateMedia({ colorScheme: 'light' });
  await page.addInitScript(() => localStorage.setItem('obra360_appearance', 'system'));
  await page.goto('/');
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'light');
  await page.emulateMedia({ colorScheme: 'dark' });
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'dark');
});

test('appearance remains usable when local storage is blocked', async ({ page }) => {
  await page.addInitScript(() =>
    Object.defineProperty(window, 'localStorage', {
      value: {
        getItem() {
          throw new Error('blocked');
        },
        setItem() {
          throw new Error('blocked');
        },
      },
    }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Obra360', exact: true })).toBeVisible();
  await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'dark');
});
test('error recovery follows the chosen palette without exposing technical details', async ({
  page,
}) => {
  await authenticated(page);
  await page.addInitScript(() => localStorage.setItem('obra360_appearance', 'light'));
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [null], total: 1, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await expect(
    page.getByRole('heading', { name: 'Não foi possível abrir esta tela' }),
  ).toBeVisible();
  expect(
    await page.locator('.error-card').evaluate((e) => getComputedStyle(e).backgroundColor),
  ).toBe('rgb(255, 255, 255)');
  await expect(page.getByRole('button', { name: 'Recarregar Aplicação' })).toBeVisible();
});
test('Google control adapts to the theme and available width', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 740 });
  await page.addInitScript(() => {
    (window as any).google = {
      accounts: {
        id: {
          initialize() {},
          renderButton(target: HTMLElement, settings: any) {
            const b = document.createElement('button');
            b.type = 'button';
            b.textContent = 'Google de teste';
            b.dataset.googleTheme = settings.theme;
            b.style.width = settings.width + 'px';
            target.appendChild(b);
          },
          cancel() {},
        },
      },
    };
  });
  await page.route('**/api/v1/auth/configuracao', (route) =>
    route.fulfill({ json: { googleClientId: 'test-client', emailRecovery: false } }),
  );
  await page.route('**/api/v1/auth/google/nonce', (route) =>
    route.fulfill({ json: { nonce: 'A'.repeat(43) } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Preferências de cookies' }).click();
  await page.getByRole('button', { name: 'Permitir login com Google' }).click();
  await expect(page.getByRole('button', { name: 'Google de teste' })).toHaveAttribute(
    'data-google-theme',
    'filled_black',
  );
  await page.evaluate(() => {
    localStorage.setItem('obra360_appearance', 'light');
    window.dispatchEvent(
      new StorageEvent('storage', { key: 'obra360_appearance', newValue: 'light' }),
    );
  });
  await expect(page.getByRole('button', { name: 'Google de teste' })).toHaveAttribute(
    'data-google-theme',
    'outline',
  );
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
});
test('touch phone uses the minimal login and can reveal and hide the password', async ({
  browser,
}) => {
  const context = await browser.newContext({
    baseURL: 'http://127.0.0.1:4174',
    viewport: { width: 390, height: 844 },
    isMobile: true,
    hasTouch: true,
  });
  try {
    const page = await context.newPage();
    await page.route('**/api/v1/instalacao', (r) => r.fulfill({ json: { necessaria: false } }));
    await page.goto('/');
    await page.getByLabel('Senha', { exact: true }).fill('SenhaApenasDeTeste');
    await page.getByRole('button', { name: 'Mostrar senha', exact: true }).tap();
    await expect(page.getByLabel('Senha', { exact: true })).toHaveAttribute('type', 'text');
    await page.getByRole('button', { name: 'Ocultar senha', exact: true }).tap();
    await expect(page.getByLabel('Senha', { exact: true })).toHaveAttribute('type', 'password');
    await page.getByRole('button', { name: 'Tema escuro', exact: true }).tap();
    await expect(page.locator('html')).toHaveAttribute('data-obra-theme', 'light');
    await expect(page.getByRole('radio')).toHaveCount(0);
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
      390,
    );
  } finally {
    await context.close();
  }
});

test('compact navigation opens, restores focus and closes on selection', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 568 });
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  const menu = page.getByRole('button', { name: 'Menu', exact: true });
  const navigation = page.getByRole('navigation', { name: 'Módulos da empresa' });
  await expect(menu).toHaveAttribute('aria-expanded', 'false');
  await expect(navigation).toBeHidden();
  await menu.click();
  await expect(navigation.getByText('Obras e projetos', { exact: true })).toBeVisible();
  const users = navigation.getByRole('button', { name: 'Usuários', exact: true });
  await expect(users).toBeVisible();
  await users.focus();
  await page.keyboard.press('Escape');
  await expect(menu).toBeFocused();
  await expect(navigation).toBeHidden();
  await menu.click();
  await users.click();
  await expect(page.getByRole('heading', { name: 'Usuários', exact: true })).toBeVisible();
  await expect(page.locator('.ws-current-page')).toHaveText('Usuários');
  await expect(menu).toHaveAttribute('aria-expanded', 'false');
  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(menu).toBeHidden();
  await expect(users).toHaveAttribute('aria-current', 'page');
});

for (const viewport of [
  { width: 280, height: 650 },
  { width: 320, height: 740 },
  { width: 360, height: 800 },
  { width: 414, height: 896 },
  { width: 768, height: 1024 },
  { width: 844, height: 390 },
  { width: 667, height: 320 },
  { width: 1024, height: 768 },
  { width: 1440, height: 900 },
  { width: 2560, height: 1440 },
]) {
  test(`themes and project dialog fit ${viewport.width}x${viewport.height}`, async ({ page }) => {
    await page.setViewportSize(viewport);
    await authenticated(page);
    await page.route('**/api/v1/workspace/registros/**', (route) =>
      route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
    );
    await page.route('**/api/v1/workspace/engenheiros', (route) => route.fulfill({ json: [] }));
    await page.goto('/');
    for (const mode of ['light', 'dark']) {
      await page.getByRole('button', { name: 'Tema escuro', exact: true }).click();
      await expect(page.locator('html')).toHaveAttribute('data-obra-theme', mode);
      expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
        viewport.width + 1,
      );
      await page.getByRole('button', { name: 'Novo projeto', exact: true }).click();
      const bounds = await page.getByRole('dialog').boundingBox();
      expect(bounds).toBeTruthy();
      expect(bounds!.x).toBeGreaterThanOrEqual(0);
      expect(bounds!.x + bounds!.width).toBeLessThanOrEqual(viewport.width + 1);
      expect(bounds!.y).toBeGreaterThanOrEqual(0);
      expect(bounds!.y + bounds!.height).toBeLessThanOrEqual(viewport.height + 1);
      await page.getByLabel('Nome do empreendimento').fill('Projeto responsivo');
      const dialog = page.getByRole('dialog');
      if (viewport.height <= 390) {
        const cancel = dialog.getByRole('button', { name: 'Cancelar', exact: true });
        await cancel.scrollIntoViewIfNeeded();
        await expect(cancel).toBeInViewport({ ratio: 0.95 });
        await cancel.click();
      } else {
        await dialog.getByRole('button', { name: /Fechar/ }).click();
      }
      await expect(dialog).toHaveCount(0);
    }
  });
}
test('connected pages and their dialogs share the login dark palette', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/resumo', (route) =>
    route.fulfill({
      json: { ordensAbertas: 0, ordensAtrasadas: 0, materiaisAbaixoMinimo: 0, custoConsumido: 0 },
    }),
  );
  await page.route('**/api/v1/workspace/engenheiros', (route) => route.fulfill({ json: [] }));
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Projetos', exact: true })).toBeVisible();
  expect(await page.locator('.ws-shell').evaluate((e) => getComputedStyle(e).backgroundColor)).toBe(
    'rgb(17, 17, 19)',
  );
  expect(
    await page.locator('.ws-table-card').evaluate((e) => getComputedStyle(e).backgroundColor),
  ).toBe('rgb(25, 25, 28)');
      await page.getByRole('button', { name: 'Novo projeto', exact: true }).click();
  expect(await page.getByRole('dialog').evaluate((e) => getComputedStyle(e).backgroundColor)).toBe(
    'rgb(25, 25, 28)',
  );
  expect(
    await page.getByLabel('Nome do empreendimento').evaluate((e) => getComputedStyle(e).color),
  ).toBe('rgb(250, 250, 250)');
});
test('minimal login shows only account fields and derives the profile from the authenticated account', async ({
  page,
}) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Obra360', exact: true })).toBeVisible();
  await expect(page.getByRole('radio')).toHaveCount(0);
  await expect(page.locator('.access-selected')).toHaveCount(0);
  await expect(page.getByLabel('E-mail corporativo')).toHaveValue('');
  await expect(page.getByLabel('Senha', { exact: true })).toHaveValue('');
  await expect(
    page.getByRole('button', { name: 'Fazer login com o Google', exact: true }),
  ).toBeDisabled();
  await page.route('**/api/v1/auth/login', async (route) => {
    expect(route.request().postDataJSON()).not.toHaveProperty('perfil');
    await route.fulfill({ status: 401, json: { detail: 'Credenciais inválidas.' } });
  });
  await page.getByLabel('E-mail corporativo').fill('test@test.invalid');
  await page.getByLabel('Senha', { exact: true }).fill('SenhaDeTeste@12345');
  await page.getByRole('button', { name: 'Entrar na plataforma', exact: true }).click();
  await expect(page.getByRole('alert')).toBeVisible();
});

for (const [width, height, theme] of [
  [280, 650, 'dark'],
  [390, 844, 'light'],
  [1440, 900, 'dark'],
  [1440, 900, 'light'],
] as const)
  test(`minimal login fits ${width}x${height} in ${theme} with only the requested controls`, async ({
    page,
  }, testInfo) => {
    await page.setViewportSize({ width, height });
    await page.addInitScript((value) => localStorage.setItem('obra360_appearance', value), theme);
    await page.goto('/');
    await expect(page.getByRole('heading', { name: 'Obra360', exact: true })).toBeVisible();
    await expect(page.locator('input')).toHaveCount(2);
    await expect(page.getByRole('radio')).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Mostrar senha', exact: true })).toBeVisible();
    await expect(
      page.getByRole('button', { name: 'Entrar na plataforma', exact: true }),
    ).toBeVisible();
    await expect(
      page.getByRole('button', { name: 'Fazer login com o Google', exact: true }),
    ).toBeVisible();
    await expect(
      page.getByRole('button', { name: 'Esqueci minha senha', exact: true }),
    ).toHaveCount(0);
    await expect(page.getByRole('button', { name: 'Tema escuro', exact: true })).toBeVisible();
    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
      width,
    );
    await page.screenshot({
      path: testInfo.outputPath('login.png'),
      fullPage: true,
      animations: 'disabled',
    });
  });

test('Google login uses the registered account profile without a profile selector', async ({
  page,
}) => {
  await page.addInitScript(() => {
    let callback: ((value: { credential: string }) => void) | undefined;
    (window as any).google = {
      accounts: {
        id: {
          initialize(settings: { callback: typeof callback }) {
            callback = settings.callback;
          },
          renderButton(target: HTMLElement) {
            const button = document.createElement('button');
            button.type = 'button';
            button.textContent = 'Google de teste';
            button.onclick = () => callback?.({ credential: 'synthetic-google-credential' });
            target.replaceChildren(button);
          },
          cancel() {},
        },
      },
    };
  });
  await page.route('**/api/v1/auth/configuracao', (r) =>
    r.fulfill({ json: { googleClientId: 'test-client', emailRecovery: false } }),
  );
  await page.route('**/api/v1/auth/google/nonce', (r) =>
    r.fulfill({ json: { nonce: 'A'.repeat(43) } }),
  );
  await page.route('**/api/v1/auth/google', async (r) => {
    expect(r.request().postDataJSON()).toEqual({ credential: 'synthetic-google-credential' });
    await r.fulfill({ json: { token: 'synthetic-token' } });
  });
  await page.route('**/api/v1/workspace/**', (r) =>
    r.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/sessao', (r) =>
    r.fulfill({ json: { ...session, perfil: 'ENGENHEIRO' } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Preferências de cookies' }).click();
  await page.getByRole('button', { name: 'Permitir login com Google' }).click();
  await page.getByRole('button', { name: 'Google de teste', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Projetos', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Recursos humanos', exact: true })).toHaveCount(0);
  expect(await page.evaluate(() => sessionStorage.getItem('obra360_access_token'))).toBe(
    'synthetic-token',
  );
});

test('rejected credentials display an error without logging in', async ({ page }) => {
  await page.route('**/api/v1/auth/login', (route) =>
    route.fulfill({ status: 401, json: { detail: 'Credenciais inválidas' } }),
  );
  await page.goto('/');
  await page.getByLabel('E-mail corporativo').fill('usuario@test.invalid');
  await page.getByLabel('Senha', { exact: true }).fill('errada');
  await page.getByRole('button', { name: 'Entrar na plataforma' }).click();
  await expect(page.getByRole('alert')).toContainText('inválidos');
  await expect(page.getByLabel('Código de duas etapas')).toHaveCount(0);
  await expect(page.getByRole('navigation')).toHaveCount(0);
});
test('login reveals the password and has no second-factor controls', async ({ page }) => {
  await page.route('**/api/v1/auth/login', (route) => {
    expect(route.request().postDataJSON()).not.toHaveProperty('codigo');
    return route.fulfill({ status: 401, json: { detail: 'Credenciais inválidas.' } });
  });
  await page.goto('/');
  const password = page.getByLabel('Senha', { exact: true });
  await page.getByLabel('E-mail corporativo').fill('usuario@test.invalid');
  await password.fill('SenhaDeTeste@12345');
  await expect(page.getByLabel('Código de duas etapas')).toHaveCount(0);
  await page.getByRole('button', { name: 'Mostrar senha' }).click();
  await expect(password).toHaveAttribute('type', 'text');
  await page.getByRole('button', { name: 'Ocultar senha' }).click();
  await expect(password).toHaveAttribute('type', 'password');
  await page.getByRole('button', { name: 'Entrar na plataforma' }).click();
  await expect(page.getByRole('alert')).toContainText('E-mail ou senha inválidos');
  await expect(page.getByLabel('Código de duas etapas')).toHaveCount(0);
});
test('database errors are visible and never replaced with fictional works', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ status: 503, json: {} }),
  );
  await page.goto('/');
  await expect(page.getByRole('alert')).toContainText('Serviço indisponível');
  await expect(page.getByText('Residencial Jardins das Orquídeas')).toHaveCount(0);
  await expect(page.getByRole('heading', { name: 'Consulta indisponível' })).toBeVisible();
});
test('empty database has an honest empty state', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Nenhum registro cadastrado' })).toBeVisible();
  await expect(page.getByText('0 registro(s)', { exact: false })).toBeVisible();
});
test('records support page search, pagination and logout', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) => {
    const second = new URL(route.request().url()).searchParams.get('page') === '1';
    return route.fulfill({
      json: {
        items: [
          {
            id: second ? 2 : 1,
            nome: second ? 'Obra página 2' : 'Obra registrada',
            areaTotalM2: 123.45,
            vgvEstimado: 12000,
            dataInicio: '2026-01-01',
            dataPrevisaoFim: '2026-12-31',
          },
        ],
        total: 26,
        page: second ? 1 : 0,
        size: 25,
      },
    });
  });
  await page.goto('/');
  await expect(page.getByRole('cell', { name: 'Obra registrada', exact: true })).toBeVisible();
  await page.getByLabel('Buscar nesta página').fill('ausente');
  await expect(page.getByRole('heading', { name: 'Nenhum resultado nesta página' })).toBeVisible();
  await page.getByLabel('Buscar nesta página').fill('');
  await page.getByLabel('Próxima página').click();
  await expect(page.getByRole('cell', { name: 'Obra página 2' })).toBeVisible();
  await page.getByLabel('Sair da plataforma').click();
  await expect(page.getByRole('heading', { name: 'Obra360' })).toBeVisible();
  expect(await page.evaluate(() => sessionStorage.getItem('obra360_access_token'))).toBeNull();
});
test('project form saves through API and reports validation errors', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/engenheiros', (route) =>
    route.fulfill({ json: [{ id: 7, nome: 'Engenheiro de teste' }] }),
  );
  await page.route('**/api/v1/workspace/projetos', async (route) => {
    expect(route.request().method()).toBe('POST');
    expect(route.request().postDataJSON().nome).toBe('Obra cadastrada');
    await route.fulfill({ status: 201, json: { id: 1 } });
  });
  const materials: { id: number; nome: string; quantidade: number; unidade: string }[] = [];
  const waivedSteps = new Set<string>();
  await page.route('**/projetos/1/configuracao', route => route.fulfill({ json: {
    etapas: [
      { etapa: 'responsaveis', status: 'CONCLUIDA', quantidade: 1 },
      { etapa: 'equipe', status: 'CONCLUIDA', quantidade: 1 },
      { etapa: 'materiais', status: materials.length ? 'CONCLUIDA' : waivedSteps.has('materiais') ? 'NAO_SE_APLICA' : 'PENDENTE', quantidade: materials.length, ...(waivedSteps.has('materiais') ? { motivoDispensa: 'Sem materiais' } : {}) },
      { etapa: 'cronograma', status: 'PENDENTE', quantidade: 0 },
      { etapa: 'planta2d', status: 'PENDENTE', quantidade: 0 },
      { etapa: 'cliente', status: waivedSteps.has('cliente') ? 'NAO_SE_APLICA' : 'PENDENTE', quantidade: 0, ...(waivedSteps.has('cliente') ? { motivoDispensa: 'Sem portal' } : {}) },
    ],
    materiais: materials, equipes: [], cronograma: [], modelos: [],
  } }));
  await page.route('**/projetos/1/configuracao/*/dispensa', async route => {
    const step = new URL(route.request().url()).pathname.split('/').at(-2)!;
    expect(route.request().method()).toBe('PUT');
    expect(route.request().postDataJSON().justificativa.length).toBeGreaterThanOrEqual(5);
    waivedSteps.add(step);
    await route.fulfill({ json: { etapa: step, status: 'NAO_SE_APLICA' } });
  });
  await page.route('**/projetos/1/configuracao/materiais', async route => {
    expect(route.request().method()).toBe('POST');
    const material = route.request().postDataJSON();
    expect(material).toEqual({ nome: 'Cimento', quantidade: 400, unidade: 'saco' });
    materials.push({ id: 5, ...material });
    await route.fulfill({ status: 201, json: materials[0] });
  });
  await page.route('**/projetos/1/configuracao/cep/56600000', route =>
    route.fulfill({ json: { localidade: 'Salgueiro, PE' } }));
  await page.route('**/projetos/1/configuracao/materiais/5/lojas', async route => {
    expect(route.request().method()).toBe('POST');
    expect(route.request().postDataJSON()).toEqual({ cep: '56600000' });
    await route.fulfill({ json: [{ nome: 'Loja de teste', endereco: 'Salgueiro, PE', mapa: 'https://www.google.com/maps/place/loja-teste', distanciaKm: 1.2 }] });
  });
  await page.route('**/projetos/1/configuracao/opcoes', route => route.fulfill({ json: { funcionarios: [], equipes: [] } }));
  await page.route('**/projetos/1/configuracao/equipes-disponiveis', route => route.fulfill({ json: [] }));
  await page.goto('/');
  await page.getByRole('button', { name: 'Novo projeto' }).click();
  await page.getByLabel('Nome do empreendimento').fill('Obra cadastrada');
  await page.getByLabel('Engenheiro responsável').selectOption('7');
  await page.getByLabel('Área total (m²)').fill('100');
  await page.getByLabel('VGV estimado (R$)').fill('10000');
  const calendarDate = (offset: number) => {
    const date = new Date();
    date.setDate(date.getDate() + offset);
    return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`;
  };
  await expect(page.getByLabel('Data de início')).toHaveAttribute('min', calendarDate(0));
  await page.getByLabel('Data de início').fill(calendarDate(-1));
  expect(
    await page
      .getByLabel('Data de início')
      .evaluate((input: HTMLInputElement) => input.validity.rangeUnderflow),
  ).toBe(true);
  await page.getByLabel('Data de início').fill(calendarDate(2));
  await expect(page.getByLabel('Entrega prevista')).toHaveAttribute('min', calendarDate(2));
  await page.getByLabel('Entrega prevista').fill(calendarDate(1));
  await page.getByRole('button', { name: 'Cadastrar empreendimento', exact: true }).click();
  expect(
    await page
      .getByLabel('Entrega prevista')
      .evaluate((input: HTMLInputElement) => input.validity.rangeUnderflow),
  ).toBe(true);
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.getByLabel('Entrega prevista').fill(calendarDate(5));
  await page.getByRole('button', { name: 'Cadastrar empreendimento', exact: true }).click();
  await expect(page.getByRole('dialog', { name: 'Complete os vínculos operacionais' })).toBeVisible();
  const setupDialog = page.getByRole('dialog', { name: 'Complete os vínculos operacionais' });
  const materialStep = setupDialog.locator('.ws-setup-step').filter({ hasText: 'Materiais' });
  const clientStep = setupDialog.locator('.ws-setup-step').filter({ hasText: 'Cliente e acesso à unidade' });
  await materialStep.getByRole('button', { name: 'Marcar como não aplicável' }).click();
  await materialStep.getByLabel('Justificativa para Materiais').fill('Sem materiais');
  await setupDialog.evaluate(element => { element.scrollTop = element.scrollHeight; });
  await clientStep.getByRole('button', { name: 'Marcar como não aplicável' }).click();
  await clientStep.getByLabel('Justificativa para Cliente e acesso à unidade').fill('Sem portal');
  await setupDialog.evaluate(element => { element.scrollTop = 0; });
  await expect(materialStep.getByLabel('Justificativa para Materiais')).toHaveValue('Sem materiais');
  await expect(clientStep.getByLabel('Justificativa para Cliente e acesso à unidade')).toHaveValue('Sem portal');
  await setupDialog.evaluate(element => { element.scrollTop = element.scrollHeight; });
  await clientStep.getByRole('button', { name: 'Confirmar dispensa' }).click();
  await expect(clientStep.getByText('Não se aplica · Sem portal')).toBeVisible();
  await materialStep.getByRole('button', { name: 'Confirmar dispensa' }).click();
  await expect(materialStep.getByText('Não se aplica · Sem materiais')).toBeVisible();
  await setupDialog.getByLabel('Adicionar planta PDF ou imagem').setInputFiles({
    name: 'planta.png',
    mimeType: 'image/png',
    buffer: Buffer.from('planta de teste'),
  });
  await expect(setupDialog.getByRole('button', { name: 'Concluir e preparar 3D' })).toBeDisabled();
  await expect(setupDialog.getByText(/Ainda pendente: Prazo e cronograma/)).toBeVisible();
  await page.getByLabel('Material necessário').fill('Cimento');
  await page.getByLabel('Quantidade', { exact: true }).fill('400');
  await page.getByLabel('Unidade', { exact: true }).fill('saco');
  await page.getByRole('button', { name: 'Adicionar à lista' }).click();
  await page.getByLabel('CEP da obra').fill('56600000');
  await expect(page.getByRole('button', { name: 'Buscar lojas e preços' })).toBeEnabled();
  await page.getByRole('button', { name: 'Buscar lojas e preços' }).click();
  await expect(page.getByRole('link', { name: 'Loja de teste' })).toBeVisible();
  await page.getByRole('button', { name: 'Fechar configuração' }).click();
  await expect(
    page.getByText('Empreendimento cadastrado com sucesso.', { exact: true }),
  ).toBeVisible();
});
test('mobile workspace fits the viewport', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Projetos', exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  );
});

test('first installation collects real company details and creates no demo accounts', async ({
  page,
}) => {
  await page.route('**/api/v1/instalacao', async (route) => {
    if (route.request().method() === 'GET') return route.fulfill({ json: { necessaria: true } });
    const body = route.request().postDataJSON();
    expect(body.nomeFantasia).toBe('Empresa informada');
    expect(body.cnpj).toBe('12345678000190');
    expect(body.perfil).toBeUndefined();
    return route.fulfill({ status: 201, body: '' });
  });
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Configure sua empresa' })).toBeVisible();
  await page.getByLabel('Nome fantasia').fill('Empresa informada');
  await page.getByLabel('Razão social').fill('Empresa informada LTDA');
  await page.getByLabel('CNPJ').fill('12.345.678/0001-90');
  await page.getByLabel('Seu nome').fill('Administrador teste');
  await page.getByLabel('E-mail', { exact: true }).fill('admin@test.invalid');
  await page.getByLabel('Senha (mínimo de 12 caracteres)').fill('SenhaDeTeste@12345');
  await page.getByLabel('Confirme a senha').fill('SenhaDeTeste@12345');
  await page.getByRole('button', { name: 'Criar empresa e administrador' }).click();
  await expect(page.getByRole('heading', { name: 'Obra360' })).toBeVisible();
  await expect(page.getByRole('status')).toContainText('Empresa configurada');
});

test('administrator creates a private client invitation', async ({ page }) => {
  await authenticated(page);
  const token = 'a'.repeat(43);
  await page.route('**/api/v1/workspace/convites', route => {
    if (route.request().method() === 'GET') return route.fulfill({ json: [] });
    expect(route.request().postDataJSON()).toEqual({ email: 'cliente@test.invalid', perfil: 'CLIENTE' });
    return route.fulfill({ status: 201, json: { token } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Conta e atendimento', exact: true }).click();
  await page.getByLabel('E-mail do convidado').fill('cliente@test.invalid');
  await page.getByLabel('Perfil', { exact: true }).selectOption('CLIENTE');
  await page.getByRole('button', { name: 'Gerar convite', exact: true }).click();
  await expect(page.getByLabel('Link privado (exibido apenas agora)')).toHaveValue(new RegExp('#convite=' + token + '$'));
});

test('IFC reader extracts declared quantities and preserves missing values', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.goto('/');
  await page.getByRole('button', { name: 'Leitor IFC', exact: true }).click();
  await page.getByLabel('Selecionar arquivo IFC').setInputFiles('tests/fixtures/quantities.ifc');
  const wall = page.getByRole('row').filter({ hasText: 'Parede com quantidade declarada' });
  await expect(wall).toBeVisible({ timeout: 30000 });
  await expect(wall.getByRole('cell', { name: '2,5', exact: true })).toBeVisible();
  await expect(
    page
      .getByRole('row')
      .filter({ hasText: 'Parede sem quantitativos' })
      .getByRole('cell', { name: 'Não informado', exact: true }),
  ).toHaveCount(3);
});

test('customer portal shows linked records and excludes internal modules', async ({ page }) => {
  await page.addInitScript(() => sessionStorage.setItem('obra360_access_token', 'test-token'));
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'CLIENTE' } }),
  );
  await page.route('**/api/v1/portal', (route) =>
    route.fulfill({
      json: {
        perfil: 'CLIENTE',
        acessos: [{ id: 1 }],
        projetos: [{ id: 1, nome: 'Obra vinculada', entrega: '2027-01-01', progresso: null }],
        unidades: [
          {
            id: 1,
            codigo: 'AP-101',
            situacao: 'VENDIDO',
            area: 50,
            valorTabela: 100000,
            reservadaPorVoce: false,
          },
        ],
        contratos: [],
        cotacoes: [],
        chamados: [],
      },
    }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Portal de relacionamento' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'AP-101', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Histórico de atividades', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Abrir chamado', exact: true })).toBeVisible();
  await page.route('**/api/v1/portal/unidades/1/plantas', (route) =>
    route.fulfill({ json: [{ id: modelFixture.id, nome: modelFixture.nome, revisao: 1 }] }),
  );
  await page.route('**/api/v1/portal/unidades/1/plantas/1', (route) =>
    route.fulfill({ json: modelFixture }),
  );
  await page.setViewportSize({ width: 320, height: 568 });
  await page.getByRole('button', { name: 'Ver plantas da unidade' }).click();
  await page.getByRole('combobox', { name: 'Planta da unidade' }).selectOption('1');
  await page.getByRole('combobox', { name: 'Visualização da planta' }).selectOption('2d');
  await expect(page.getByRole('img', { name: 'Planta 2D em metros', exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Aumentar zoom da planta' })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
});

test('password recovery uses a generic response and resets through the API', async ({ page }) => {
  await page.route('**/api/v1/auth/configuracao', (route) =>
    route.fulfill({ json: { googleClientId: '', emailRecovery: true } }),
  );
  await page.route('**/api/v1/auth/recuperar', (route) => route.fulfill({ status: 202, body: '' }));
  await page.goto('/');
  await page.goto('/#recuperar');
  await page.getByLabel('E-mail cadastrado').fill('usuario@test.invalid');
  await page.getByRole('button', { name: 'Enviar link de recuperação' }).click();
  await expect(page.getByRole('status')).toContainText('Se existir uma conta ativa');
  await page.route('**/api/v1/auth/redefinir', (route) => route.fulfill({ status: 204, body: '' }));
  await page.goto('/#recuperar=' + 'A'.repeat(43));
  await page
    .getByLabel('Nova senha (mínimo de 12 caracteres)', { exact: true })
    .fill('SenhaNovaSegura@12345');
  await page.getByLabel('Confirme a nova senha').fill('SenhaNovaSegura@12345');
  await page.getByRole('button', { name: 'Salvar nova senha' }).click();
  await expect(page.getByRole('status')).toContainText('Senha redefinida');
});

test('HR dossier renders salary changes on mobile without showing personal identifiers', async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.addInitScript(() => sessionStorage.setItem('obra360_access_token', 'test-token'));
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'RH' } }),
  );
  await page.route('**/api/v1/workspace/rh/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    const event = {
      id: 1,
      funcionarioId: 7,
      responsavel: 'Responsável de teste',
      tipo: 'ALTERACAO',
      motivo: 'Revisão de teste',
      dataReferencia: '2026-11-06',
      registradoEm: '2026-11-06T12:00:00-03:00',
      camposAlterados: ['salarioBase'],
      anterior: { salarioBase: '3000.00' },
      atual: { nome: 'Pessoa de teste', salarioBase: '3500.00' },
    };
    return route.fulfill({
      json: path.endsWith('/historico')
        ? { items: [event], total: 1 }
        : path.includes('/opcoes/')
          ? []
          : path.endsWith('/resumo')
            ? {}
            : { items: [], total: 0 },
    });
  });
  await page.goto('/');
  await page
    .getByRole('navigation', { name: 'Seções de RH' })
    .getByRole('button', { name: 'Histórico funcional', exact: true })
    .click();
  await expect(
    page.getByRole('heading', { name: 'Histórico funcional', exact: true }),
  ).toBeVisible();
  await expect(page.getByRole('cell', { name: /3.500,00/ })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
  await page
    .getByRole('navigation', { name: 'Seções de RH' })
    .getByRole('button', { name: 'Documentos privados', exact: true })
    .click();
  await expect(
    page.getByRole('heading', { name: 'Nenhum documento privado encontrado' }),
  ).toBeVisible();
  await page.getByRole('button', { name: 'Enviar documento privado', exact: true }).click();
  await expect(page.getByLabel('Arquivo privado', { exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
});

const modelFixture = {
  id: 1,
  projetoObraId: 1,
  nome: 'Modelo de teste',
  versao: 0,
  revisao: 1,
  arquivado: false,
  atualizadoEm: '2026-11-06T12:00:00Z',
  documento: {
    schemaVersao: 1,
    pavimentos: [{ id: 'floor-a', nome: 'Térreo', cota: 0, altura: 2.8 }],
    elementos: [],
  },
};
test('a plant opens directly from its project details in the model editor', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({
      json: { items: [{ id: 1, nome: 'Obra com planta' }], total: 1, page: 0, size: 25 },
    }),
  );
  await page.route('**/api/v1/workspace/opcoes/**', (route) =>
    route.fulfill({ json: [{ id: 1, nome: 'Obra com planta' }] }),
  );
  await page.route('**/api/v1/workspace/detalhes/**', (route) =>
    route.fulfill({
      json: {
        registro: { id: 1, nome: 'Obra com planta' },
        indicadores: [],
        secoes: [
          {
            key: 'plantas',
            title: 'Plantas e modelos 2D/3D',
            resource: '',
            columns: [
              { label: 'ID', type: 'text' },
              { label: 'Modelo', type: 'text' },
            ],
            rows: [[1, 'Modelo de teste']],
            total: 1,
            page: 0,
          },
        ],
      },
    }),
  );
  await page.route('**/api/v1/workspace/modelador/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith('/rascunho')) return route.fulfill({ status: 204 });
    return route.fulfill({
      json: path.endsWith('/modelos/1')
        ? modelFixture
        : path.endsWith('/revisoes')
          ? { items: [], total: 0 }
          : { items: [modelFixture], total: 1 },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Projetos', exact: true }).click();
  await page.getByRole('button', { name: 'Obra com planta', exact: true }).click();
  await page.getByRole('button', { name: 'Abrir planta', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  await expect(page.getByLabel('Obra do modelo', { exact: true })).toHaveValue('1');
  await expect(page.getByLabel('Nome do modelo', { exact: true })).toHaveValue('Modelo de teste');
});
async function mockModelEditor(
  page: import('@playwright/test').Page,
  role = 'SUPER_ADMIN',
  model: unknown = modelFixture,
  other?: typeof modelFixture,
) {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: role } }),
  );
  await page.route('**/api/v1/workspace/opcoes/projetos**', (route) =>
    route.fulfill({ json: [{ id: 1, nome: 'Obra de teste' }] }),
  );
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/modelador/**', (route) => {
    const path = new URL(route.request().url()).pathname;
    if (path.endsWith('/rascunho')) return route.fulfill({ status: 204 });
    if (route.request().method() === 'PUT')
      return route.fulfill({ status: 409, json: { detail: 'Outra sessão salvou este modelo.' } });
    return route.fulfill({
      json: path.endsWith('/revisoes')
        ? { items: [], total: 0 }
        : path.endsWith('/modelos/1')
          ? model
          : other && path.endsWith(`/modelos/${other.id}`)
            ? other
            : { items: other ? [model, other] : [model], total: other ? 2 : 1 },
    });
  });
  await page.goto('/');
  await openModelFixture(page);
}
async function openModelFixture(page: import('@playwright/test').Page) {
  await expect(page.getByLabel('Sair da plataforma')).toBeVisible();
  const menu = page.getByRole('button', { name: 'Menu', exact: true });
  if (await menu.isVisible()) await menu.click();
  await page.getByRole('button', { name: 'Modelador 2D/3D', exact: true }).click();
  await page.getByLabel('Obra do modelo', { exact: true }).selectOption('1');
  await page.getByRole('button', { name: /Modelo de teste/ }).click();
  await expect(page.getByLabel('Nome do modelo', { exact: true })).toHaveValue('Modelo de teste');
}
for (const variant of ['single', 'gap', 'paired-outlines'])
  test(`calibrated 2D references automatically create a 3D wall draft: ${variant}`, async ({
    page,
  }) => {
    await mockModelEditor(page);
    await page.getByText('Usar planta PDF ou imagem como referência', { exact: true }).click();
    const image = await page.evaluate((variant) => {
      const c = document.createElement('canvas');
      c.width = 200;
      c.height = 200;
      const ctx = c.getContext('2d')!;
      ctx.fillStyle = 'white';
      ctx.fillRect(0, 0, 200, 200);
      ctx.fillStyle = '#555';
      if (variant === 'paired-outlines') {
        ctx.fillRect(20, 20, 160, 3);
        ctx.fillRect(20, 27, 160, 3);
      } else if (variant === 'gap') {
        ctx.fillRect(20, 20, 65, 4);
        ctx.fillRect(105, 20, 75, 4);
      } else ctx.fillRect(20, 20, 160, 4);
      return c.toDataURL('image/png').split(',')[1];
    }, variant);
    await page.getByLabel('Arquivo da planta', { exact: true }).setInputFiles({
      name: 'parede.png',
      mimeType: 'image/png',
      buffer: Buffer.from(image, 'base64'),
    });
    const plan = page.getByRole('img', { name: 'Planta 2D editável em metros', exact: true });
    await expect(plan.locator('image')).toHaveCount(1);
    await page.getByLabel('Distância real (m)', { exact: true }).fill('6');
    await page.getByRole('button', { name: 'Calibrar escala', exact: true }).click();
    await plan.scrollIntoViewIfNeeded();
    const points = await plan.locator('image').evaluate((node) => {
      const image = node as SVGImageElement,
        b = image.getBBox();
      return [0.25, 0.75].map((f) => {
        const point = new DOMPoint(b.x + b.width * f, b.y + b.height / 2).matrixTransform(
          image.getScreenCTM()!,
        );
        return { x: point.x, y: point.y };
      });
    });
    for (const point of points) await page.mouse.click(point.x, point.y);
    await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(
      variant === 'gap' ? 2 : 1,
    );
    await page.getByLabel('Modo de visualização do modelo', { exact: true }).selectOption('3d');
    await expect(page.getByRole('img', { name: 'Vista 3D do modelo', exact: true })).toBeVisible();
    await expect(page.getByText('Alterações não salvas', { exact: true })).toBeVisible();
  });

test('recognized plan walls can replace the demo grid and its linked openings', async ({ page }) => {
  const existingModel = {
    ...modelFixture,
    documento: {
      schemaVersao: 2,
      pavimentos: modelFixture.documento.pavimentos,
      elementos: [
        geometryWall('h0-0'),
        geometryWall('abertura-0', { tipo: 'PORTA', paredeId: 'h0-0' }),
      ],
    },
  };
  await mockModelEditor(page, 'SUPER_ADMIN', existingModel);
  await page.getByText('Usar planta PDF ou imagem como referência', { exact: true }).click();
  const image = await page.evaluate(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 200;
    canvas.height = 200;
    const context = canvas.getContext('2d')!;
    context.fillStyle = 'white';
    context.fillRect(0, 0, 200, 200);
    context.fillStyle = '#555';
    context.fillRect(20, 20, 160, 3);
    context.fillRect(20, 27, 160, 3);
    return canvas.toDataURL('image/png').split(',')[1];
  });
  await page.getByLabel('Arquivo da planta', { exact: true }).setInputFiles({
    name: 'planta-com-grade-existente.png',
    mimeType: 'image/png',
    buffer: Buffer.from(image, 'base64'),
  });
  const plan = page.getByRole('img', { name: 'Planta 2D editável em metros', exact: true });
  await page.getByLabel('Distância real (m)', { exact: true }).fill('6');
  await page.getByRole('button', { name: 'Calibrar escala', exact: true }).click();
  await plan.scrollIntoViewIfNeeded();
  const points = await plan.locator('image').evaluate((node) => {
    const image = node as SVGImageElement,
      bounds = image.getBBox();
    return [0.25, 0.75].map((fraction) => {
      const point = new DOMPoint(
        bounds.x + bounds.width * fraction,
        bounds.y + bounds.height / 2,
      ).matrixTransform(image.getScreenCTM()!);
      return { x: point.x, y: point.y };
    });
  });
  for (const point of points) await page.mouse.click(point.x, point.y);
  await expect(page.getByRole('button', { name: /Substituir paredes e aberturas existentes/ })).toBeVisible();
  await page.getByRole('button', { name: 'Substituir paredes e aberturas existentes' }).click();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await expect(page.getByText(/substituiu as paredes e aberturas vinculadas/)).toBeVisible();
});

test('model draft survives reload and is cleared only after the official save', async ({
  page,
}) => {
  await mockModelEditor(page);
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  await expect(page.getByText('Rascunho guardado neste navegador.', { exact: true })).toBeVisible();
  page.once('dialog', (dialog) => dialog.accept());
  await page.reload();
  await openModelFixture(page);
  await expect(page.getByRole('button', { name: 'Adicionar parede', exact: true })).toBeDisabled();
  await page.getByRole('button', { name: 'Recuperar rascunho', exact: true }).click();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await page.route('**/api/v1/workspace/modelador/modelos/1', async (route) => {
    if (route.request().method() !== 'PUT') return route.fallback();
    const body = route.request().postDataJSON();
    expect(body.documento.elementos).toHaveLength(1);
    await route.fulfill({ json: { ...modelFixture, ...body, versao: 1, revisao: 2 } });
  });
  await page.getByRole('button', { name: 'Salvar modelo', exact: true }).click();
  await expect(page.getByText('Salvo · revisão 2', { exact: true })).toBeVisible();
  expect(
    await page.evaluate(() =>
      Object.keys(localStorage).filter((key) => key.startsWith('obra360:model-draft:')),
    ),
  ).toEqual([]);
});

test('a draft from an older model version can be exported without replacing the newer version', async ({
  page,
}) => {
  await mockModelEditor(page);
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  await expect(page.getByText('Rascunho guardado neste navegador.', { exact: true })).toBeVisible();
  const [changedWall, addedWall] = await page.evaluate(() => {
    const key = Object.keys(localStorage).find((item) => item.startsWith('obra360:model-draft:'))!;
    return JSON.parse(localStorage.getItem(key)!).draft.documento.elementos;
  });
  await page.route('**/api/v1/workspace/modelador/modelos/1', (route) =>
    route.fulfill({
      json: {
        ...modelFixture,
        versao: 1,
        revisao: 2,
        documento: {
          ...modelFixture.documento,
          elementos: [
            { ...changedWall, nome: 'Parede antes da edição' },
            { ...addedWall, id: 'parede-removida', nome: 'Parede removida' },
          ],
        },
      },
    }),
  );
  page.once('dialog', (dialog) => dialog.accept());
  await page.reload();
  await openModelFixture(page);
  await expect(page.getByText(/O modelo mudou no banco/)).toBeVisible();
  await expect(page.getByRole('button', { name: 'Recuperar rascunho', exact: true })).toHaveCount(
    0,
  );
  await page.getByRole('button', { name: 'Comparar com o banco', exact: true }).click();
  const comparison = page.getByRole('region', { name: 'Comparação de plantas' });
  const server = comparison.getByRole('region', { name: 'Planta do banco' });
  const local = comparison.getByRole('region', { name: 'Planta do rascunho' });
  await expect(server.getByRole('heading', { name: 'Banco · revisão 2' })).toBeVisible();
  await expect(local.locator('[data-element-id][data-change=added]')).toHaveCount(1);
  await expect(comparison.getByText('Adicionado: 1', { exact: true })).toBeVisible();
  await expect(server.locator('[data-element-id][data-change=removed]')).toHaveCount(1);
  await expect(server.locator('[data-element-id][data-change=modified]')).toHaveCount(1);
  await expect(local.locator('[data-element-id][data-change=modified]')).toHaveCount(1);
  expect(await local.locator('svg[role=img]').getAttribute('viewBox')).toEqual(
    await server.locator('svg[role=img]').getAttribute('viewBox'),
  );
  await comparison.getByRole('button', { name: 'Fechar comparação' }).click();
  const downloaded = page.waitForEvent('download');
  await page.getByRole('button', { name: 'Baixar rascunho JSON', exact: true }).click();
  expect((await downloaded).suggestedFilename()).toMatch(/\.json$/);
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(2);
});
test('a delayed JSON import cannot land in a different model', async ({ page }) => {
  await page.addInitScript(() => {
    const read = File.prototype.text;
    File.prototype.text = function () {
      if (this.name !== 'importacao-lenta.json') return read.call(this);
      return new Promise<string>((resolve, reject) => {
        (window as any).releaseModelImport = () => read.call(this).then(resolve, reject);
      });
    };
  });
  await mockModelEditor(page, 'SUPER_ADMIN', modelFixture, {
    ...modelFixture,
    id: 2,
    nome: 'Segundo modelo',
  });
  await page.getByLabel('Arquivo de projeto JSON').setInputFiles({
    name: 'importacao-lenta.json',
    mimeType: 'application/json',
    buffer: Buffer.from(
      JSON.stringify({
        formato: 'obra360-modelador',
        versaoFormato: 1,
        nome: 'Importação para o primeiro modelo',
        documento: modelFixture.documento,
      }),
    ),
  });
  await page.waitForFunction(() => !!(window as any).releaseModelImport);
  await page.getByRole('button', { name: /Segundo modelo/ }).click();
  const name = page.getByLabel('Nome do modelo', { exact: true });
  await expect(name).toHaveValue('Segundo modelo');
  await page.evaluate(async () => {
    await (window as any).releaseModelImport();
    await new Promise((resolve) => setTimeout(resolve, 0));
  });
  await expect(name).toHaveValue('Segundo modelo');
  await expect(page.getByText('Alterações não salvas', { exact: true })).toHaveCount(0);
});
test('3D gizmo moves a real mesh and creates a single undoable document edit', async ({ page }) => {
  const wall = geometryWall('wall-a');
  await mockModelEditor(page, 'SUPER_ADMIN', {
    ...modelFixture,
    documento: geometryDraft([wall]).documento,
  });
  await page.getByLabel('Modo de visualização do modelo', { exact: true }).selectOption('3d');
  await page.locator('.model-element-list').getByRole('button').click();
  await page.getByRole('button', { name: 'Mover 3D', exact: true }).click();
  const canvas = page.getByRole('img', { name: 'Vista 3D do modelo', exact: true });
  await canvas.scrollIntoViewIfNeeded();
  const rect = (await canvas.boundingBox())!;
  const radius = new THREE.Vector3(4, 2.8, 0.2).length() * 0.8;
  const camera = new THREE.PerspectiveCamera(45, rect.width / rect.height, 0.01, 50000);
  camera.position.set(radius, 1.4 + radius * 0.8, radius);
  camera.lookAt(0, 1.4, 0);
  camera.updateMatrixWorld();
  const factor = (camera.position.length() * 1.9 * Math.tan((45 * Math.PI) / 360) * 1.05) / 4;
  const project = (x: number) => {
    const p = new THREE.Vector3(x, 0, 0).project(camera);
    return { x: rect.x + ((p.x + 1) * rect.width) / 2, y: rect.y + ((1 - p.y) * rect.height) / 2 };
  };
  const from = project(factor * 0.45),
    to = project(factor * 0.45 + 1);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 12 });
  await page.mouse.up();
  await expect
    .poll(async () => Number(await page.getByLabel('Posição X (m)', { exact: true }).inputValue()))
    .toBeCloseTo(1, 1);
  await page.getByRole('button', { name: 'Desfazer', exact: true }).click();
  await page.locator('.model-element-list').getByRole('button').click();
  await expect(page.getByLabel('Posição X (m)', { exact: true })).toHaveValue('0');
  await page.getByRole('button', { name: 'Refazer', exact: true }).click();
  await page.locator('.model-element-list').getByRole('button').click();
  await expect
    .poll(async () => Number(await page.getByLabel('Posição X (m)', { exact: true }).inputValue()))
    .toBeCloseTo(1, 1);
});
test('3D scaling preserves the dimensions of child openings and Escape cancels a drag', async ({
  page,
}) => {
  const wall = geometryWall('wall-a'),
    window = geometryWall('window', {
      tipo: 'JANELA',
      paredeId: wall.id,
      deslocamento: 0.5,
      base: 1,
      largura: 1,
      altura: 1.2,
    });
  await mockModelEditor(page, 'SUPER_ADMIN', {
    ...modelFixture,
    documento: geometryDraft([wall, window]).documento,
  });
  await page.getByLabel('Modo de visualização do modelo', { exact: true }).selectOption('3d');
  const wallButton = page
    .locator('.model-element-list')
    .getByRole('button', { name: 'Parede · wall-a', exact: true });
  await wallButton.click();
  await page.getByRole('button', { name: 'Dimensionar 3D', exact: true }).click();
  const canvas = page.getByRole('img', { name: 'Vista 3D do modelo', exact: true });
  await canvas.scrollIntoViewIfNeeded();
  const rect = (await canvas.boundingBox())!,
    radius = new THREE.Vector3(4, 2.8, 0.2).length() * 0.8;
  const camera = new THREE.PerspectiveCamera(45, rect.width / rect.height, 0.01, 50000);
  camera.position.set(radius, 1.4 + radius * 0.8, radius);
  camera.lookAt(0, 1.4, 0);
  camera.updateMatrixWorld();
  const factor = (camera.position.length() * 1.9 * Math.tan((45 * Math.PI) / 360) * 1.05) / 4;
  const project = (x: number) => {
    const p = new THREE.Vector3(x, 0, 0).project(camera);
    return { x: rect.x + ((p.x + 1) * rect.width) / 2, y: rect.y + ((1 - p.y) * rect.height) / 2 };
  };
  const from = project(factor * 0.45),
    to = project(factor * 0.45 * 1.25);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 10 });
  await page.mouse.up();
  await expect
    .poll(async () => Number(await page.getByLabel('Largura (m)', { exact: true }).inputValue()))
    .toBeCloseTo(5, 1);
  await page
    .locator('.model-element-list')
    .getByRole('button', { name: 'Janela · window', exact: true })
    .click();
  await expect(page.getByLabel('Largura (m)', { exact: true })).toHaveValue('1');
  await expect(page.getByLabel('Deslocamento na parede (m)', { exact: true })).toHaveValue('0.5');
  await wallButton.click();
  await page.getByRole('button', { name: 'Mover 3D', exact: true }).click();
  await canvas.scrollIntoViewIfNeeded();
  const current = (await canvas.boundingBox())!;
  const corrected = (p: { x: number; y: number }) => ({
    x: p.x + current.x - rect.x,
    y: p.y + current.y - rect.y,
  });
  const start = corrected(from),
    end = corrected(project(factor * 0.45 + 1));
  await page.mouse.move(start.x, start.y);
  await page.mouse.down();
  await page.mouse.move(end.x, end.y, { steps: 10 });
  await canvas.press('Escape');
  await page.mouse.up();
  await wallButton.click();
  await expect(page.getByLabel('Posição X (m)', { exact: true })).toHaveValue('0');
  await page.getByRole('button', { name: 'Desfazer', exact: true }).click();
  await wallButton.click();
  await expect(page.getByLabel('Largura (m)', { exact: true })).toHaveValue('4');
});
test('geometry findings can be inspected and become stale after editing', async ({ page }) => {
  await mockModelEditor(page, 'SUPER_ADMIN', {
    ...modelFixture,
    documento: geometryDraft([geometryWall('a'), geometryWall('b')]).documento,
  });
  const panel = page.getByRole('region', { name: 'Conferência da geometria' });
  // A named section is exposed as a region for keyboard and screen-reader navigation.
  await panel.getByRole('button', { name: 'Verificar geometria', exact: true }).click();
  const finding = panel.locator('li').filter({ hasText: 'Possível interferência' });
  await expect(finding).toHaveCount(1);
  await finding.getByRole('button', { name: 'Inspecionar', exact: true }).click();
  await expect(page.getByText('2 elemento(s) · 2 selecionado(s)', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  await expect(
    panel.getByText('O modelo mudou. Execute a conferência novamente.', { exact: true }),
  ).toBeVisible();
});
test('read-only model profiles never receive 3D transformation tools', async ({ page }) => {
  await mockModelEditor(page, 'AUDITOR', {
    ...modelFixture,
    documento: geometryDraft([geometryWall('a')]).documento,
  });
  await page.locator('.model-element-list').getByRole('button').click();
  await expect(page.getByRole('group', { name: 'Edição na vista 3D' })).toHaveCount(0);
  await expect(
    page.getByRole('button', { name: 'Verificar geometria', exact: true }),
  ).toBeVisible();
});

test('losing WebGL removes transformation tools while retaining the editable 2D document', async ({
  page,
}) => {
  await mockModelEditor(page, 'SUPER_ADMIN', {
    ...modelFixture,
    documento: geometryDraft([geometryWall('a')]).documento,
  });
  await page.locator('.model-element-list').getByRole('button').click();
  await page.getByRole('button', { name: 'Mover 3D', exact: true }).click();
  await page
    .getByRole('img', { name: 'Vista 3D do modelo', exact: true })
    .dispatchEvent('webglcontextlost', { cancelable: true });
  await expect(
    page.getByText(
      'A vista 3D perdeu o contexto gráfico. Use a planta 2D e recarregue a vista após salvar.',
      { exact: true },
    ),
  ).toBeVisible();
  await expect(page.getByRole('group', { name: 'Edição na vista 3D' })).toHaveCount(0);
  await expect(
    page.getByRole('img', { name: 'Planta 2D editável em metros', exact: true }),
  ).toBeVisible();
  await expect(page.getByLabel('Posição X (m)', { exact: true })).toHaveValue('0');
  await page.getByLabel('Posição X (m)', { exact: true }).fill('1');
  await page.getByRole('button', { name: 'Aplicar propriedades', exact: true }).click();
  await expect(page.getByText('Alterações não salvas', { exact: true })).toBeVisible();
});

test('changing appearance preserves the model draft and the WebGL canvas', async ({ page }) => {
  await mockModelEditor(page);
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  const canvas = page.getByRole('img', { name: 'Vista 3D do modelo', exact: true });
  await expect(canvas).toBeVisible();
  await canvas.evaluate((node) => node.setAttribute('data-same-canvas', 'yes'));
  await page.getByRole('button', { name: 'Tema escuro', exact: true }).click();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await expect(canvas).toHaveAttribute('data-same-canvas', 'yes');
  await expect(page.getByText('Alterações não salvas', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Tema escuro', exact: true }).click();
  await expect(canvas).toHaveAttribute('data-same-canvas', 'yes');
});

test('model editor draws a wall on the snapped plan and preserves draft after conflict', async ({
  page,
}) => {
  await mockModelEditor(page);
  await page.getByLabel('Modo de visualização do modelo', { exact: true }).selectOption('2d');
  await page.getByRole('button', { name: 'Desenhar parede', exact: true }).click();
  const plan = page.getByRole('img', { name: 'Planta 2D editável em metros', exact: true });
  await plan.scrollIntoViewIfNeeded();
  const rect = await plan.boundingBox();
  expect(rect).toBeTruthy();
  await page.mouse.move(rect!.x + rect!.width * 0.4, rect!.y + rect!.height * 0.4);
  await page.mouse.down();
  // Simulate the gesture ending before the browser delivered a final move event.
  await plan.dispatchEvent('pointerup', {
    bubbles: true,
    pointerId: 1,
    clientX: rect!.x + rect!.width * 0.65,
    clientY: rect!.y + rect!.height * 0.4,
  });
  await page.mouse.up();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  const width = Number(await page.getByLabel('Largura (m)', { exact: true }).inputValue());
  expect(width).toBeGreaterThan(0.1);
  await page.getByRole('button', { name: 'Salvar modelo', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Outra sessão salvou');
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await expect(page.getByText('Alterações não salvas', { exact: true })).toBeVisible();
  await page.getByRole('button', { name: 'Desfazer', exact: true }).click();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(0);
});

test('model viewer is read only for auditor and fits a mobile viewport', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await mockModelEditor(page, 'AUDITOR');
  await expect(page.getByRole('button', { name: 'Novo modelo', exact: true })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Adicionar parede', exact: true })).toBeDisabled();
  await expect(page.getByLabel('Nome do modelo', { exact: true })).toBeDisabled();
  const plan = page.getByRole('img', { name: 'Planta 2D em metros', exact: true });
  const beforeZoom = await plan.getAttribute('viewBox');
  await page.getByRole('button', { name: 'Aumentar zoom da planta' }).click();
  await expect(plan).not.toHaveAttribute('viewBox', beforeZoom!);
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(390);
});

function referencePdf() {
  const stream = '2 w 20 50 m 180 50 l S';
  const objects = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /MediaBox [0 0 200 100] /Contents 4 0 R /Resources << >> >>',
    `<< /Length ${stream.length} >>\nstream\n${stream}\nendstream`,
  ];
  let pdf = '%PDF-1.4\n';
  const offsets = objects.map((object, index) => {
    const offset = pdf.length;
    pdf += `${index + 1} 0 obj\n${object}\nendobj\n`;
    return offset;
  });
  const table = pdf.length;
  pdf += 'xref\n0 5\n0000000000 65535 f \n';
  for (const offset of offsets) pdf += `${String(offset).padStart(10, '0')} 00000 n \n`;
  pdf += `trailer\n<< /Root 1 0 R /Size 5 >>\nstartxref\n${table}\n%%EOF\n`;
  return Buffer.from(pdf);
}

test('PDF and image references calibrate a real measurement and produce a 3D wall', async ({
  page,
}) => {
  await mockModelEditor(page);
  await page.getByText('Usar planta PDF ou imagem como referência', { exact: true }).click();
  const input = page.getByLabel('Arquivo da planta', { exact: true });
  const plan = page.getByRole('img', { name: 'Planta 2D editável em metros', exact: true });
  await input.setInputFiles({
    name: 'planta.pdf',
    mimeType: 'application/pdf',
    buffer: referencePdf(),
  });
  await expect(plan.locator('image')).toHaveCount(1, { timeout: 15000 });
  await page.getByLabel('Distância real (m)', { exact: true }).fill('6');
  await page.getByRole('button', { name: 'Calibrar escala', exact: true }).click();
  await plan.scrollIntoViewIfNeeded();
  async function points() {
    return plan.locator('image').evaluate((node) => {
      const image = node as SVGImageElement;
      const box = image.getBBox();
      return [0.25, 0.75].map((fraction) => {
        const point = new DOMPoint(
          box.x + box.width * fraction,
          box.y + box.height / 2,
        ).matrixTransform(image.getScreenCTM()!);
        return { x: point.x, y: point.y };
      });
    });
  }
  for (const point of await points()) await page.mouse.click(point.x, point.y);
  await expect(page.getByText('Escala calibrada.', { exact: false })).toBeVisible();
  const [start, end] = await points();
  await page.mouse.move(start.x, start.y);
  await page.mouse.down();
  await page.mouse.move(end.x, end.y, { steps: 8 });
  await page.mouse.up();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  const recognizedWidth = Number(await page.getByLabel('Largura (m)', { exact: true }).inputValue());
  expect(recognizedWidth).toBeGreaterThan(9);
  expect(recognizedWidth).toBeLessThan(10);
  await expect(page.getByRole('img', { name: 'Vista 3D do modelo' })).toBeVisible();
  await page.getByRole('button', { name: 'Remover referência' }).click();
  await expect(plan.locator('image')).toHaveCount(0);
  const png = await page.evaluate(() => {
    const canvas = document.createElement('canvas');
    canvas.width = 200;
    canvas.height = 100;
    canvas.getContext('2d')!.fillRect(20, 49, 160, 2);
    return canvas.toDataURL().split(',')[1];
  });
  await input.setInputFiles({
    name: 'planta.png',
    mimeType: 'image/png',
    buffer: Buffer.from(png, 'base64'),
  });
  await expect(plan.locator('image')).toHaveCount(1);
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await page.setViewportSize({ width: 320, height: 740 });
  expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(320);
});

test('timelapse plays saved revisions without replacing an unsaved model draft', async ({
  page,
}) => {
  await mockModelEditor(page, 'SUPER_ADMIN', { ...modelFixture, revisao: 2 });
  await page.route(/\/revisoes\/[12]$/, (route) => {
    const numero = Number(route.request().url().split('/').at(-1));
    return route.fulfill({
      json: {
        ...modelFixture,
        numero,
        motivo: 'Quadro salvo',
        criadoEm: modelFixture.atualizadoEm,
      },
    });
  });
  await page.getByRole('button', { name: 'Adicionar parede', exact: true }).click();
  await page.getByText(/Revisões salvas/).click();
  await page.getByRole('button', { name: 'Abrir timelapse' }).click();
  const timeline = page.getByRole('region', { name: 'Timelapse das revisões' });
  await expect(timeline.getByText(/Revisão exibida: 1/)).toBeVisible();
  await timeline.getByRole('button', { name: 'Reproduzir timelapse' }).click();
  await expect(timeline.getByText(/Revisão exibida: 2/)).toBeVisible();
  await page.getByRole('button', { name: 'Fechar timelapse' }).click();
  await expect(page.locator('.model-element-list').getByRole('button')).toHaveCount(1);
  await expect(page.getByText('Alterações não salvas', { exact: true })).toBeVisible();
});

test('wall geometry subtracts the real area of doors and windows', () => {
  const wall: ModelElement = {
    id: 'w',
    pavimentoId: 'f',
    tipo: 'PAREDE',
    nome: 'Parede',
    x: 0,
    z: 0,
    base: 0,
    largura: 5,
    profundidade: 0.15,
    altura: 2.8,
    rotacao: 0,
    cor: '#cccccc',
    paredeId: null,
    deslocamento: 0,
  };
  const door: ModelElement = {
    ...wall,
    id: 'd',
    tipo: 'PORTA',
    paredeId: 'w',
    largura: 0.9,
    altura: 2.1,
  };
  const window: ModelElement = {
    ...wall,
    id: 'j',
    tipo: 'JANELA',
    paredeId: 'w',
    largura: 1,
    altura: 1,
    base: 1.2,
    deslocamento: 1.8,
  };
  const area = wallCells(wall, [wall, door, window]).reduce(
    (sum, cell) => sum + cell.width * cell.height,
    0,
  );
  expect(area).toBeCloseTo(5 * 2.8 - 0.9 * 2.1 - 1, 6);
});

test('plan topology keeps shared corners and dimensions consistent while finding real rooms', () => {
  const wall = (id: string, a: number, b: number, c: number, d: number) => ({
    id,
    pavimentoId: 'f',
    tipo: 'PAREDE',
    nome: id,
    x: (a + c) / 2,
    z: (b + d) / 2,
    base: 0,
    largura: Math.hypot(c - a, d - b),
    profundidade: 0.15,
    altura: 2.8,
    rotacao: (-Math.atan2(d - b, c - a) * 180) / Math.PI,
    cor: '#cccccc',
    paredeId: null,
    deslocamento: 0,
  });
  const rectangle = {
    schemaVersao: 1,
    pavimentos: [{ id: 'f', nome: 'Térreo', cota: 0, altura: 2.8 }],
    elementos: [
      wall('a', 0, 0, 4, 0),
      wall('b', 4, 0, 4, 3),
      wall('c', 4, 3, 0, 3),
      wall('d', 0, 3, 0, 0),
    ],
  };
  const doc: any = JSON.parse(JSON.stringify(rectangle));
  topology.connectWalls(doc, 'f');
  rooms.refreshRoomLabels(doc, 'f');
  doc.ambientes[0].nome = 'Sala';
  const original = rooms.detectRooms(doc, 'f')[0];
  const a = doc.elementos[0];
  doc.cotas = [
    {
      id: 'cota',
      pavimentoId: 'f',
      tipo: 'ALINHADA',
      ax: 0,
      az: 0,
      bx: 4,
      bz: 0,
      afastamento: -0.4,
      noAId: a.noInicioId,
      noBId: a.noFimId,
    },
  ];
  doc.nos.find((n: any) => n.id === a.noFimId).x = 5;
  topology.syncTopology(doc);
  const moved = rooms.detectRooms(doc, 'f');
  const divider: any = JSON.parse(JSON.stringify(rectangle));
  divider.elementos.push(wall('middle', 2, 0, 2, 3));
  const dangling: any = JSON.parse(JSON.stringify(rectangle));
  dangling.elementos.push(wall('spur', 2, 0, 2, 1.5));
  const nested: any = {
    schemaVersao: 1,
    pavimentos: rectangle.pavimentos,
    elementos: [
      wall('o1', 0, 0, 6, 0),
      wall('o2', 6, 0, 6, 6),
      wall('o3', 6, 6, 0, 6),
      wall('o4', 0, 6, 0, 0),
      wall('i1', 2, 2, 4, 2),
      wall('i2', 4, 2, 4, 4),
      wall('i3', 4, 4, 2, 4),
      wall('i4', 2, 4, 2, 2),
    ],
  };
  const result = {
    nodes: doc.nos.length,
    area: original.area,
    perimeter: original.perimetro,
    movedArea: moved[0].area,
    dimension: topology.dimensionGeometry(doc.cotas[0]).comprimento,
    name: rooms.matchRoom(doc.ambientes[0], moved) ? doc.ambientes[0].nome : null,
    split: rooms.detectRooms(divider, 'f').map((r: any) => r.area),
    spur: rooms.detectRooms(dangling, 'f').map((r: any) => r.area),
    nested: rooms
      .detectRooms(nested, 'f')
      .map((r: any) => r.area)
      .sort((a: number, b: number) => a - b),
  };
  expect(result.nodes).toBe(4);
  expect(result.area).toBeCloseTo(12, 5);
  expect(result.perimeter).toBeCloseTo(14, 5);
  expect(result.movedArea).toBeCloseTo(13.5, 5);
  expect(result.dimension).toBeCloseTo(5, 5);
  expect(result.name).toBe('Sala');
  expect(result.split).toEqual([6, 6]);
  expect(result.spur).toEqual([12]);
  expect(result.nested).toEqual([4, 32]);
});

function annotatedFixture() {
  const points = [
    [0, 0],
    [4, 0],
    [4, 3],
    [0, 3],
  ];
  const nodes = points.map(([x, z], i) => ({ id: `n${i}`, pavimentoId: 'f', x, z }));
  const elements = points.map(([x, z], i) => {
    const [b, d] = points[(i + 1) % 4];
    return {
      id: `w${i}`,
      pavimentoId: 'f',
      tipo: 'PAREDE',
      nome: `Parede ${i + 1}`,
      x: (x + b) / 2,
      z: (z + d) / 2,
      base: 0,
      largura: Math.hypot(b - x, d - z),
      profundidade: 0.15,
      altura: 2.8,
      rotacao: (-Math.atan2(d - z, b - x) * 180) / Math.PI,
      cor: '#cccccc',
      paredeId: null,
      deslocamento: 0,
      noInicioId: `n${i}`,
      noFimId: `n${(i + 1) % 4}`,
    };
  });
  return {
    ...modelFixture,
    documento: {
      schemaVersao: 2,
      pavimentos: [{ id: 'f', nome: 'Térreo', cota: 0, altura: 2.8 }],
      elementos: elements,
      nos: nodes,
      cotas: [
        {
          id: 'dim',
          pavimentoId: 'f',
          tipo: 'ALINHADA',
          ax: 0,
          az: 0,
          bx: 4,
          bz: 0,
          afastamento: -0.4,
          noAId: 'n0',
          noBId: 'n1',
        },
      ],
      ambientes: [
        {
          id: 'room',
          pavimentoId: 'f',
          nome: 'Sala',
          x: 2,
          z: 1.5,
          paredeIds: elements.map((e) => e.id),
        },
      ],
    },
  };
}

test('annotated plan prints at a physical scale and blocks automatic shrinking', async ({
  page,
}) => {
  await mockModelEditor(page, 'SUPER_ADMIN', annotatedFixture());
  await page.getByText('Preparar impressão em escala', { exact: true }).click();
  await page.getByLabel('Escala da planta', { exact: true }).selectOption('20');
  await expect(
    page.getByRole('button', { name: 'Abrir planta para impressão', exact: true }),
  ).toBeDisabled();
  await page.getByLabel('Escala da planta', { exact: true }).selectOption('50');
  const popupEvent = page.waitForEvent('popup');
  await page.getByRole('button', { name: 'Abrir planta para impressão', exact: true }).click();
  const popup = await popupEvent;
  await expect(popup.getByRole('heading', { name: 'PLANTA ARQUITETÔNICA' })).toBeVisible();
  await expect(popup.getByText('ESCALA 1:50', { exact: true })).toBeVisible();
  const millimeters = await popup
    .getByRole('img', { name: 'Planta para impressão em escala' })
    .evaluate((svg: any) => (svg.getScreenCTM().a * 4 * 25.4) / 96);
  expect(millimeters).toBeCloseTo(80, 1);
  await expect(popup.getByText('12.00 m² (eixo)', { exact: true })).toBeVisible();
  await popup.close();
});

test('homologation details are available in data quality without a dashboard banner', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({
      json: { ...session, empresa: { ...session.empresa, ambienteDados: 'HOMOLOGACAO' } },
    }),
  );
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/dados/diagnostico', (route) =>
    route.fulfill({
      json: {
        geradoEm: '2026-11-06T12:00:00Z',
        ambienteDados: 'HOMOLOGACAO',
        contagens: { usuarios: 10, obras: 1 },
        perfisAtivos: { SUPER_ADMIN: 1, RH: 1 },
        alertas: [
          {
            codigo: 'BASE_DE_TESTE',
            quantidade: 1,
            mensagem: 'Dados de teste, sem comprovação factual.',
          },
        ],
        escopo: 'Não comprova identidade cadastral ou aceite humano.',
      },
    }),
  );
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'Projetos', exact: true })).toBeVisible();
  await expect(page.getByText('AMBIENTE DE HOMOLOGAÇÃO', { exact: true })).toHaveCount(0);
  await page.getByRole('button', { name: 'Qualidade dos dados', exact: true }).click();
  await expect(
    page.getByRole('heading', { name: 'Qualidade dos dados', exact: true }),
  ).toBeVisible();
  await expect(page.getByText('BASE DE TESTE', { exact: true })).toBeVisible();
  await expect(
    page.getByText('Não comprova identidade cadastral ou aceite humano.', { exact: true }),
  ).toBeVisible();
});

test('account and integrations offer local files without MFA or cloud storage', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  for (const resource of ['minhas-sessoes', 'atendimento', 'convites'])
    await page.route(`**/api/v1/workspace/${resource}`, (route) => route.fulfill({ json: [] }));
  await page.route('**/api/v1/workspace/licenca', (route) =>
    route.fulfill({
      json: {
        plano: 'PILOTO',
        usuariosAtivos: 1,
        convitesPendentes: 0,
        projetos: 0,
        modelos: 0,
        limiteUsuarios: 50,
        limiteProjetos: 50,
        limiteModelos: 500,
      },
    }),
  );
  await page.route('**/api/v1/workspace/integracoes', (route) =>
    route.fulfill({ json: { armazenamento: 'local', iaConfigurada: false } }),
  );
  const removedRequests: string[] = [];
  page.on('request', (request) => {
    if (request.url().includes('/workspace/mfa')) removedRequests.push(request.url());
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Conta e atendimento', exact: true }).click();
  await expect(
    page.getByRole('heading', { name: 'Conta e atendimento', exact: true }),
  ).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Autenticação em duas etapas' })).toHaveCount(0);
  await expect(page.getByLabel('Código de duas etapas (se ativado)')).toHaveCount(0);
  await expect(page.getByText('Plano: PILOTO.', { exact: false })).toBeVisible();
  await expect(page.getByLabel('Confirme sua senha')).toBeVisible();
  expect(removedRequests).toEqual([]);
  await page.getByRole('button', { name: 'Integrações', exact: true }).click();
  await expect(page.getByText('Armazenamento local', { exact: true })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Amazon S3' })).toHaveCount(0);
});

test('work order teams follow the contract and reset when its project changes', async ({
  page,
}) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/registros/**', (route) =>
    route.fulfill({ json: { items: [], total: 0, page: 0, size: 25 } }),
  );
  await page.route('**/api/v1/workspace/opcoes/contratos**', (route) =>
    route.fulfill({
      json: [
        { id: 11, nome: 'Contrato A', empreendimento: 'Obra A' },
        { id: 22, nome: 'Contrato B', empreendimento: 'Obra B' },
      ],
    }),
  );
  const requested: string[] = [];
  await page.route('**/api/v1/workspace/opcoes/equipes**', (route) => {
    const contract = new URL(route.request().url()).searchParams.get('contratoServicoId');
    requested.push(contract || '');
    return route.fulfill({
      json:
        contract === '11'
          ? [{ id: 101, nome: 'Equipe A', empreendimento: 'Obra A' }]
          : [{ id: 202, nome: 'Equipe B', empreendimento: 'Obra B' }],
    });
  });
  let saved = false;
  await page.route('**/api/v1/workspace/ordens', (route) => {
    expect(route.request().postDataJSON()).toMatchObject({
      contratoServicoId: '22',
      equipeTrabalhoId: '202',
    });
    saved = true;
    return route.fulfill({ status: 201, json: { id: 1 } });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Ordens de serviço', exact: true }).click();
  await page.getByRole('button', { name: 'Nova ordem de serviço', exact: true }).click();
  const contract = page.getByLabel('Contrato', { exact: true });
  const team = page.getByLabel('Equipe', { exact: true });
  await expect(team).toBeDisabled();
  expect(requested).toEqual([]);
  await contract.selectOption('11');
  await team.selectOption('101');
  await expect(team.locator('option:checked')).toContainText('Obra A');
  await contract.selectOption('22');
  await expect(team).toHaveValue('');
  await team.selectOption('202');
  await expect(team.locator('option[value="101"]')).toHaveCount(0);
  await expect(team.locator('option:checked')).toContainText('Obra B');
  await page.getByLabel('Descrição do serviço').fill('Serviço na segunda obra');
  await page.getByRole('button', { name: 'Salvar', exact: true }).click();
  await expect(page.getByRole('dialog')).toHaveCount(0);
  expect(saved).toBe(true);
  expect(requested).toEqual(['11', '22']);
});

test('HR clears the job when the department changes', async ({ page }) => {
  await authenticated(page);
  await page.route('**/api/v1/workspace/sessao', (route) =>
    route.fulfill({ json: { ...session, perfil: 'RH' } }),
  );
  await page.route('**/api/v1/workspace/rh/**', (route) => {
    const url = new URL(route.request().url());
    if (url.pathname.endsWith('/opcoes/departamentos'))
      return route.fulfill({
        json: [
          { id: 1, nome: 'Departamento A' },
          { id: 2, nome: 'Departamento B' },
        ],
      });
    if (url.pathname.endsWith('/opcoes/cargos'))
      return route.fulfill({
        json:
          url.searchParams.get('departamentoId') === '1'
            ? [{ id: 10, nome: 'Cargo A' }]
            : [{ id: 20, nome: 'Cargo B' }],
      });
    return route.fulfill({
      json: url.pathname.includes('/opcoes/')
        ? []
        : url.pathname.endsWith('/resumo')
          ? {}
          : { items: [], total: 0 },
    });
  });
  await page.goto('/');
  await page.getByRole('button', { name: 'Cadastrar funcionário', exact: true }).click();
  const department = page.getByLabel('Departamento', { exact: true });
  const job = page.getByLabel('Função / cargo', { exact: true });
  await expect(job).toBeDisabled();
  await department.selectOption('1');
  await job.selectOption('10');
  await department.selectOption('2');
  await expect(job).toHaveValue('');
  await job.selectOption('20');
  await expect(job.locator('option[value="10"]')).toHaveCount(0);
});
