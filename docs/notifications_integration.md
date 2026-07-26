# Guia de Integração - Notificações e Alertas (Server-Sent Events - SSE)

Este guia descreve os detalhes de integração para o domínio de **Notificações e Alertas de Sistema** no projeto **realtime-lab**, utilizando a tecnologia **Server-Sent Events (SSE)**.

---

## 1. Visão Geral do Protocolo SSE

Diferente do WebSocket (que é bidirecional), o **Server-Sent Events (SSE)** é um protocolo unidirecional (apenas do servidor para o cliente) baseado no protocolo HTTP padrão. É a escolha ideal para feeds de notícias, notificações e logs do sistema, pois é extremamente leve e tem suporte nativo a reconexão automática nos navegadores modernos.

* **Endpoint de Streaming:** `http://localhost:8080/api/notifications/stream`
* **MIME-Type de Resposta:** `text/event-stream`
* **Tempo de Timeout da Conexão:** 1 hora (3.600.000 ms)

---

## 2. Endpoints HTTP

A API de notificações possui os seguintes caminhos públicos:

### 2.1. Conexão do Stream (Server-Sent Events)
* **Método:** `GET`
* **Path:** `/api/notifications/stream`
* **Headers de Resposta:**
  * `Content-Type: text/event-stream`
  * `Cache-Control: no-cache`
  * `Connection: keep-alive`
* **Comportamento:** O servidor abre uma conexão persistente. Cada novo alerta gerado no sistema (seja via rotinas automatizadas ou trigger de API) é enviado imediatamente para o cliente como uma linha de dados JSON.

### 2.2. Histórico de Alertas (REST)
* **Método:** `GET`
* **Path:** `/api/notifications/history`
* **Comportamento:** Retorna uma lista contendo os últimos 50 alertas armazenados no MongoDB. Útil para preencher a tela de notificações no carregamento inicial da página.

### 2.3. Endpoint de Teste (Disparar Alerta Manualmente)
* **Método:** `POST`
* **Path:** `/api/notifications/health`
* **Query Parameters:**
  * `level` (Opcional - Valores: `INFO`, `WARNING`, `ERROR`, `SUCCESS` - Padrão: `INFO`)
  * `title` (Opcional - Padrão: `"Alerta de Teste"`)
* **Comportamento:** Cria um novo alerta e faz o broadcast imediato via SSE para todos os clientes conectados.

---

## 3. Modelo de Payload (SystemAlert JSON)

Os dados transmitidos via SSE ou retornados pela API de histórico seguem a estrutura de `SystemAlert`:

```json
{
  "id": "64beb0f41e2f5b40ad819f2c",
  "title": "Alerta de Uso de CPU",
  "message": "Este é um evento gerado em tempo real pelo servidor via SSE!",
  "type": "WARNING",
  "timestamp": "2026-07-26T10:31:00Z"
}
```

### Atributos do Objeto `SystemAlert`

| Atributo | Tipo | Descrição |
| :--- | :--- | :--- |
| `id` | `String` | Identificador único gerado automaticamente pelo MongoDB. |
| `title` | `String` | Título curto do alerta/notificação. |
| `message` | `String` | Mensagem detalhada contendo a descrição do evento. |
| `type` | `String` | Nível do alerta: `INFO`, `WARNING`, `ERROR` ou `SUCCESS`. |
| `timestamp` | `String` | Horário do evento formatado em ISO-8601 UTC. |

---

## 4. Diagrama de Fluxo (SSE)

O diagrama abaixo ilustra como a conexão do stream é mantida aberta e como as notificações são propagadas do servidor ao cliente.

```mermaid
sequenceDiagram
    autonumber
    participant Cliente as Frontend (EventSource)
    participant Servidor as Backend (Spring Boot)
    participant DB as MongoDB

    Note over Cliente, Servidor: 1. Conexão Inicial
    Cliente->>Servidor: GET /api/notifications/stream (Header: text/event-stream)
    Servidor-->>Cliente: Conexão Estabelecida (Status 200, Mantida Aberta)
    
    Note over Cliente, Servidor: 2. Transmissão de Notificações
    Note over Servidor: (Evento de Sistema ou Injeção disparada)
    Servidor->>DB: Salva novo SystemAlert
    Servidor-->>Cliente: Envia dados (Event Stream Payload)
    Note over Cliente: Executa callback onmessage e renderiza notificação toast

    Note over Cliente, Servidor: 3. Manutenção da Conexão (Timeout ou Quedas)
    Note over Cliente, Servidor: A cada queda física de rede, o navegador tenta restabelecer o stream automaticamente.
```

---

## 5. Exemplo de Implementação (JavaScript Nativo)

Por ser suportado nativamente pelo navegador, não é necessária nenhuma biblioteca externa para consumir SSE. Podemos utilizar a classe padrão `EventSource`:

```javascript
let eventSource = null;

export function connectNotifications(onNotificationReceived) {
    const streamUrl = 'http://localhost:8080/api/notifications/stream';
    
    // 1. Instancia o EventSource nativo apontando para o endpoint do stream
    eventSource = new EventSource(streamUrl);

    // 2. Ouvinte de novas mensagens/alertas
    eventSource.onmessage = (event) => {
        try {
            // Os dados do evento chegam no atributo 'data' serializados em string
            const alertData = JSON.parse(event.data);
            console.log("Nova notificação recebida:", alertData);
            onNotificationReceived(alertData);
        } catch (error) {
            console.error("Falha ao parsear payload do alerta:", error);
        }
    };

    // 3. Ouvinte de estado da conexão (Sucesso / Estabelecida)
    eventSource.onopen = (event) => {
        console.log("Conexão com o stream de notificações estabelecida!");
    };

    // 4. Tratamento de Erros e Reconexão
    eventSource.onerror = (error) => {
        console.error("Erro no canal de notificações SSE.");
        if (eventSource.readyState === EventSource.CLOSED) {
            console.log("Conexão fechada. O navegador tentará reconectar em breve...");
        } else if (eventSource.readyState === EventSource.CONNECTING) {
            console.log("Tentando reconectar ao stream...");
        }
    };
}

// 5. Encerramento manual da conexão
export function disconnectNotifications() {
    if (eventSource !== null) {
        eventSource.close();
        console.log("Stream de notificações encerrado.");
    }
}
```

---

## 6. Boas Práticas e Tratamentos

1. **Reconexão Nativa**: O navegador lida com reconexão de forma automática. Se o backend for derrubado ou reiniciado, o `EventSource` continuará tentando reconectar periodicamente sem intervenção manual de código no frontend.
2. **Histórico Prévio**: O SSE é puramente em tempo real e não envia dados do passado ao conectar. Ao carregar a aplicação, faça primeiro um `fetch` tradicional ao endpoint `/api/notifications/history` para carregar o histórico recente de alertas e, logo em seguida, chame a conexão do stream para ouvir os novos eventos em tempo real.
3. **Limpeza de Recursos**: Lembre-se de invocar `eventSource.close()` no desmontar de componentes frontend (ex: `useEffect` cleanup no React) para evitar vazamento de threads/conexões HTTP ativas (HTTP Emitters) no servidor.
