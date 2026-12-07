# EntregaFácil

App Android para gerenciamento de solicitação e entrega de EPI (Equipamento de Proteção Individual), desenvolvido como projeto de portfólio com arquitetura MVVM e Jetpack Compose.

---

## Stack

- **Linguagem:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Arquitetura:** MVVM (ViewModel + StateFlow)
- **Navegação:** Navigation Compose
- **Dados:** Repository pattern com FakeRepository (mock em memória, sem backend real)
- **Coroutines:** `viewModelScope` + `delay()` simulando latência de rede

---

## Contexto e papéis

Todos os funcionários da empresa usam o app com login e senha próprios. A diferença de acesso é definida por grupo:

| Papel | Grupo | O que pode fazer |
|-------|-------|-----------------|
| **Funcionário comum** | — | Solicitar EPIs, acompanhar suas próprias solicitações |
| **Operador de Segurança** | Segurança do Trabalho | Tudo do funcionário + aprovar/recusar solicitações, agendar e confirmar entregas |

> O operador é também um funcionário. Ele pode solicitar EPIs para si mesmo pelo mesmo fluxo, e ainda gerencia as solicitações dos demais.

---

## Usuários disponíveis no mock

| Login | Senha | Nome | Grupo Seg. Trabalho |
|-------|-------|------|:-------------------:|
| `joao.silva` | `1234` | João Silva | — |
| `maria.santos` | `1234` | Maria Santos | — |
| `carlos.oliveira` | `1234` | Carlos Oliveira | — |
| `ana.ferreira` | `1234` | Ana Ferreira | ✓ |
| `pedro.costa` | `1234` | Pedro Costa | ✓ |

---

## Fluxo do app

```
Login
  │
  ▼
Home
  ├── Minhas Solicitações ──► lista das suas solicitações com status
  │
  ├── Catálogo de EPIs ──► lista de EPIs ──► Solicitar EPI
  │                                              │
  │                              ┌──────────────┴──────────────┐
  │                         < 90 dias                      ≥ 90 dias
  │                        (bloqueado)                   (pode solicitar)
  │
  └── Entregas de EPI [somente Seg. Trabalho]
        │
        ▼
      Lista de solicitações pendentes
        │
        ▼
      Gerenciar Solicitação
        ├── Em análise → Aprovar (seleciona data) ou Recusar (informa motivo)
        └── Agendado   → Confirmar Entrega ou Reagendar (seleciona nova data)
```

**Status de uma solicitação:**

```
Em análise → Agendado → Entregue (encerrado)
          └→ Recusado  (encerrado)
```

---

## Passo a passo: como usar o app

### Como funcionário comum (`joao.silva`)

**1. Fazer login**
- Abra o app
- Digite `joao.silva` no campo Usuário
- Digite `1234` no campo Senha
- Toque em **Entrar**

**2. Tela Home**
- Você verá dois cards: **Minhas Solicitações** e **Catálogo de EPIs**
- Toque em **Catálogo de EPIs**

**3. Catálogo de EPIs**
- Aparece a lista de todos os EPIs com status **Disponível** ou **Indisponível**
- O Colete Refletivo está marcado como indisponível (não clicável)
- Toque em **Capacete de Segurança** (disponível)

**4. Solicitar EPI — caso permitido (Capacete)**
- O app verifica que João entregou o último Capacete há 100 dias (> 90 dias)
- A tela de solicitação é exibida com o botão **Solicitar EPI**
- Toque em **Solicitar EPI**
- A solicitação é criada com status **Em análise**
- O app retorna ao Home automaticamente

**5. Solicitar EPI — caso bloqueado (Luva)**
- Volte ao **Catálogo de EPIs** e toque em **Luva de Proteção**
- O app verifica que João recebeu a última Luva há apenas 30 dias (< 90 dias)
- Um modal aparece: *"Você ainda não atingiu o prazo de 90 dias..."*
- Toque em **Entendido** para voltar

**6. Ver suas solicitações**
- Na Home, toque em **Minhas Solicitações**
- Você verá todas as suas solicitações com os status:
  - `Em análise` — aguardando aprovação do operador
  - `Agendado` — aprovada, com data de retirada
  - `Entregue` — concluída
  - `Recusado` — negada pelo operador (mostra o motivo)

---

### Como operador de segurança (`ana.ferreira`)

**1. Fazer login**
- Digite `ana.ferreira` e senha `1234`
- Na Home você verá **três cards**: Minhas Solicitações, Catálogo de EPIs e **Entregas de EPI**

**2. Gerenciar solicitações pendentes**
- Toque em **Entregas de EPI**
- Aparecem as solicitações de outros funcionários com status **Em análise** ou **Agendado**
- Existem dados pré-carregados: a Bota de Maria Santos está em análise

**3. Aprovar uma solicitação**
- Toque no card da solicitação de Maria Santos (Bota de Segurança — Em análise)
- Toque em **Aprovar e Agendar Data**
- Selecione uma data no calendário e toque em **Confirmar**
- A solicitação passa para **Agendado**
- Volte à lista e veja o status atualizado

**4. Recusar uma solicitação**
- Na tela de Gerenciar, toque em **Recusar Solicitação**
- Digite o motivo (ex: "Estoque indisponível no momento")
- Toque em **Recusar**
- A solicitação passa para **Recusado**

**5. Confirmar uma entrega**
- Toque em uma solicitação com status **Agendado** (ex: Protetor Auricular de Maria Santos)
- Toque em **Confirmar Entrega**
- Confirme no dialog
- A solicitação passa para **Entregue** (encerrada)

**6. Reagendar uma entrega**
- Na tela de uma solicitação Agendada, toque em **Reagendar Data**
- Selecione a nova data e confirme
- A data agendada é atualizada

**7. O operador também é funcionário**
- Volte ao Home e toque em **Catálogo de EPIs**
- Ana Ferreira pode solicitar EPIs para si mesma normalmente
- O fluxo de 90 dias se aplica a ela também

---

## Dados pré-carregados no mock

| ID | Usuário | EPI | Status | Detalhe |
|----|---------|-----|--------|---------|
| 1 | João Silva | Capacete de Segurança | Entregue | Entregue há 100 dias → **pode** solicitar novamente |
| 2 | João Silva | Luva de Proteção | Entregue | Entregue há 30 dias → **não pode** solicitar novamente |
| 3 | Maria Santos | Bota de Segurança | Em análise | Aguardando aprovação do operador |
| 4 | Carlos Oliveira | Óculos de Proteção | Recusado | Motivo: "Estoque insuficiente no momento" |
| 5 | Maria Santos | Protetor Auricular | Agendado | Data: 3 dias a partir de hoje |

---

## Catálogo de EPIs

| EPI | Status |
|-----|--------|
| Capacete de Segurança | Disponível |
| Luva de Proteção | Disponível |
| Bota de Segurança | Disponível |
| Óculos de Proteção | Disponível |
| Protetor Auricular | Disponível |
| Colete Refletivo | **Indisponível** |

---

## Regra dos 90 dias

A solicitação de um EPI é **bloqueada** se qualquer uma destas condições for verdadeira:

1. O funcionário já possui uma solicitação **ativa** (Em análise ou Agendada) para o mesmo EPI
2. A última **entrega confirmada** do mesmo EPI foi há menos de 90 dias

---

## Estrutura do projeto

```
app/src/main/java/com/segepi/entregafacil/
├── auth/
│   └── SessionManager.kt          # Singleton com usuário logado na sessão
├── model/
│   ├── Usuario.kt                 # Funcionário com grupo de acesso
│   ├── EpiCatalogo.kt             # EPI com status de disponibilidade
│   ├── SolicitacaoEpi.kt          # Solicitação com ciclo de vida completo
│   └── StatusSolicitacao.kt       # EmAnalise, Agendado, Entregue, Recusado
├── repository/
│   ├── EpiRepository.kt           # Interface do repositório
│   └── FakeEpiRepository.kt       # Mock em memória com delay simulado
├── viewmodel/
│   ├── AuthViewModel.kt           # Login / logout
│   ├── CatalogoViewModel.kt       # Catálogo de EPIs
│   ├── SolicitarEpiViewModel.kt   # Verificação dos 90 dias + criação de solicitação
│   ├── MinhasSolicitacoesViewModel.kt
│   └── EntregasViewModel.kt       # Aprovação, agendamento e confirmação de entrega
├── navigation/
│   ├── AppDestination.kt          # Rotas tipadas
│   └── AppNavGraph.kt             # NavHost e conexão entre telas
└── ui/screens/
    ├── LoginScreen.kt
    ├── HomeScreen.kt              # Cards condicionais por grupo de acesso
    ├── CatalogoEpisScreen.kt
    ├── SolicitarEpiScreen.kt      # Bloqueia se < 90 dias
    ├── MinhasSolicitacoesScreen.kt
    ├── EntregasEpiScreen.kt       # Somente Segurança do Trabalho
    └── GerenciarSolicitacaoScreen.kt
```
