# Guia de Integração - Métricas do Sistema (HTTP Polling)

Este guia descreve os detalhes de integração para o domínio de **Métricas do Sistema** (como consumo de CPU) no projeto **realtime-lab**, cobrindo o uso de **Short Polling** e **Long Polling** via HTTP.

---

## 1. Visão Geral das Estratégias de Polling

O monitoramento de métricas no sistema pode ser consumido pelo frontend de duas formas:
1. **Short Polling (Polling Curto):** O cliente envia requisições HTTP regulares a cada intervalo de tempo fixo (ex: a cada 3 segundos) para coletar novos dados.
2. **Long Polling (Polling Longo):** O cliente abre uma conexão HTTP que o servidor mantém suspensa (por até 10 segundos) até que um novo dado seja gravado ou ocorra timeout. Assim que recebe a resposta, o cliente imediatamente dispara uma nova requisição.

---

## 2. Endpoints HTTP

A API de métricas está exposta nos seguintes caminhos:

### 2.1. Short Polling
* **Método:** `GET`
* **Path:** `/api/metrics/short`
* **Query Parameters:**
  * `since` (Opcional - Formato ISO-8601 UTC, ex: `2026-07-26T14:45:00Z`): Retorna apenas métricas registradas após este instante.
* **Comportamento:**
  * Se `since` for omitido: O servidor retorna os últimos 30 registros ordenados por data decrescente.
  * Se `since` for informado: Retorna as métricas inseridas após esse horário ordenadas por data crescente. Responde instantaneamente.

### 2.2. Long Polling
* **Método:** `GET`
* **Path:** `/api/metrics/long`
* **Query Parameters:**
  * `since` (Opcional - Formato ISO-8601 UTC): O instante base para busca de novos dados.
* **Comportamento:**
  * Se houver dados novos desde `since`, o servidor responde imediatamente com a lista de dados.
  * Se não houver novos dados, o servidor segura a requisição aberta por até **10 segundos**.
  * Se uma nova métrica for gravada no banco enquanto a requisição estiver suspensa, a requisição é respondida imediatamente com a nova métrica.
  * Caso atinja os 10 segundos sem dados, a requisição retorna uma lista vazia (`[]`) com status HTTP 200.

### 2.3. Endpoint Auxiliar para Teste (Injeção de Métricas)
* **Método:** `POST`
* **Path:** `/api/metrics/test-inject`
* **Query Parameters:**
  * `name` (Opcional - Padrão: `CPU_USAGE`): Nome da métrica.
  * `value` (Obrigatório - Double): Valor numérico da métrica.
* **Comportamento:** Salva uma nova métrica no MongoDB e notifica/desbloqueia todos os clientes suspensos no Long Polling.

---

## 3. Estrutura da Payload (SystemMetric JSON)

Os dados de resposta são retornados em formato de lista (Array JSON) onde cada elemento segue o modelo de `SystemMetric`:

```json
[
  {
    "id": "64beac5a1e2f5b40ad819f2a",
    "name": "CPU_USAGE",
    "value": 45.8,
    "timestamp": "2026-07-26T10:30:15Z"
  }
]
```

* `id` (`String`): ID gerado automaticamente.
* `name` (`String`): Identificador do tipo da métrica.
* `value` (`Double`): Valor numérico coletado.
* `timestamp` (`String`): Instante da gravação no formato UTC ISO-8601.

---

## 4. Comparativo de Fluxo (Short vs Long Polling)

```mermaid
sequenceDiagram
    autonumber
    
    rect rgb(240, 248, 255)
        Note over Cliente, Servidor: Fluxo Short Polling (Intervalo Fixo)
        Cliente->>Servidor: GET /api/metrics/short?since=T0
        Servidor-->>Cliente: [ ] (Sem dados novos) - Resposta imediata
        Note over Cliente: Espera 3 segundos...
        Cliente->>Servidor: GET /api/metrics/short?since=T0
        Servidor-->>Cliente: [ Metric1 ] - Resposta imediata
    end

    rect rgb(255, 240, 245)
        Note over Cliente, Servidor: Fluxo Long Polling (Conexão Suspensa)
        Cliente->>Servidor: GET /api/metrics/long?since=T0
        Note over Servidor: Sem dados. Segura requisição...
        Note over Servidor: (Nova métrica injetada por simulador)
        Servidor-->>Cliente: [ Metric1 ] - Responde imediatamente
        Note over Cliente: Processa dado e dispara nova requisição
        Cliente->>Servidor: GET /api/metrics/long?since=T1
        Note over Servidor: Sem dados. Segura requisição...
        Note over Servidor: Passam-se 10 segundos (Timeout)
        Servidor-->>Cliente: [ ] - Responde com lista vazia
        Note over Cliente: Dispara nova requisição imediatamente
        Cliente->>Servidor: GET /api/metrics/long?since=T1
    end
```

---

## 5. Exemplo de Implementação (JavaScript)

### 5.1. Implementando Short Polling
```javascript
const SHORT_POLLING_INTERVAL = 3000; // 3 segundos
let shortPollIntervalId = null;
let lastShortTimestamp = new Date().toISOString();

function startShortPolling(onDataReceived) {
    shortPollIntervalId = setInterval(async () => {
        try {
            const url = `http://localhost:8080/api/metrics/short?since=${encodeURIComponent(lastShortTimestamp)}`;
            const response = await fetch(url);
            const metrics = await response.json();
            
            if (metrics.length > 0) {
                // Atualiza o timestamp com a métrica mais recente recebida
                lastShortTimestamp = metrics[metrics.length - 1].timestamp;
                onDataReceived(metrics);
            }
        } catch (error) {
            console.error("Erro no Short Polling:", error);
        }
    }, SHORT_POLLING_INTERVAL);
}

function stopShortPolling() {
    if (shortPollIntervalId) {
        clearInterval(shortPollIntervalId);
    }
}
```

### 5.2. Implementando Long Polling (Recomendado para Tempo Real Eficiente)
```javascript
let isLongPollingActive = false;
let lastLongTimestamp = new Date().toISOString();

async function startLongPolling(onDataReceived) {
    isLongPollingActive = true;
    
    while (isLongPollingActive) {
        try {
            const url = `http://localhost:8080/api/metrics/long?since=${encodeURIComponent(lastLongTimestamp)}`;
            const response = await fetch(url);
            
            if (response.status === 200) {
                const metrics = await response.json();
                
                if (metrics.length > 0) {
                    // Atualiza o timestamp para a próxima chamada
                    lastLongTimestamp = metrics[metrics.length - 1].timestamp;
                    onDataReceived(metrics);
                }
            } else {
                // Em caso de erro HTTP (ex: 502/504 proxy timeout), aguarda um pouco antes de tentar novamente
                await new Promise(resolve => setTimeout(resolve, 3000));
            }
        } catch (error) {
            console.error("Erro no Long Polling, tentando novamente em 3s...", error);
            await new Promise(resolve => setTimeout(resolve, 3000));
        }
    }
}

function stopLongPolling() {
    isLongPollingActive = false;
}
```
