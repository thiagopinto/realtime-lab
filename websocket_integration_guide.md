# Guia de Integração com WebSocket (STOMP + SockJS)

Este guia descreve os detalhes técnicos de como integrar uma aplicação frontend (como React, Angular, Vue ou JS puro) com os serviços de WebSocket do projeto **realtime-lab**.

---

## 1. Fluxo de Comunicação (Arquitetura)

Abaixo está o diagrama do ciclo de vida da conexão de um cliente ao WebSocket para o chat em tempo real.

```mermaid
sequenceDiagram
    participant Client as Frontend (STOMP Client)
    participant Server as Backend (Spring Boot)
    participant DB as MongoDB
    
    Client->>Server: Conectar em "/ws" (usando SockJS)
    Server-->>Client: Conexão Estabelecida (ID de Sessão STOMP)
    
    Client->>Server: Inscrever-se (Subscribe) em "/topic/messages"
    
    Note over Client, Server: Entrando no Chat
    Client->>Server: Enviar para "/app/chat.addUser" com payload={sender: "Thiago", type: "JOIN"}
    Server->>Server: Vincula "username" -> "Thiago" na sessão HTTP/STOMP
    Server->>DB: Salva mensagem tipo JOIN no banco
    Server-->>Client: Transmite para todos em "/topic/messages" payload={sender: "Thiago", type: "JOIN", timestamp: ...}
    
    Note over Client, Server: Conversando
    Client->>Server: Enviar para "/app/chat.send" com payload={sender: "Thiago", content: "Olá!", type: "CHAT"}
    Server->>DB: Salva mensagem tipo CHAT no banco
    Server-->>Client: Transmite para todos em "/topic/messages" payload={sender: "Thiago", content: "Olá!", type: "CHAT", ...}
    
    Note over Client, Server: Desconexão
    Client-xServer: Desconexão física ou fechamento da aba
    Server->>Server: EventListener de Desconexão captura evento
    Server->>DB: Salva mensagem tipo LEAVE no banco
    Server-->>Client: Transmite para todos em "/topic/messages" payload={sender: "Thiago", type: "LEAVE", ...}
```

---

## 2. Endpoints e Destinos STOMP

A configuração de WebSocket está exposta da seguinte forma:

* **Endpoint de Conexão (Handshake):** `http://localhost:8080/ws`
  > [!IMPORTANT]
  > O backend exige suporte a **SockJS**. Portanto, no seu client de WebSocket, você deve configurar o fallback do SockJS apontando para `/ws`.

### Destinos de Inscrição (Subscrição)
Para ouvir eventos do servidor, assine o tópico correspondente:
* **`/topic/messages`**: Canal público onde são transmitidas todas as mensagens de chat (`CHAT`, `JOIN`, `LEAVE`).

### Destinos de Envio (Publicação)
Para interagir com o backend, envie payloads JSON aos seguintes destinos:
* **`/app/chat.addUser`**: Deve ser enviado logo após estabelecer a conexão para registrar o usuário na sala.
* **`/app/chat.send`**: Envia uma mensagem convencional para os outros membros da sala.

---

## 3. Modelo dos Dados (JSON Payloads)

### Tipos de Mensagem (`type`)
* `JOIN`: Entrada do usuário na sala.
* `CHAT`: Mensagem de texto tradicional.
* `LEAVE`: Notificação de saída (disparada automaticamente no backend).

### Estrutura do Objeto `ChatMessage`

```json
{
  "sender": "NomeDoUsuario",
  "content": "Conteúdo da mensagem (apenas se type for CHAT)",
  "type": "JOIN | CHAT | LEAVE"
}
```

> [!NOTE]
> Os atributos `id` e `timestamp` são gerados e enriquecidos automaticamente pelo backend no momento de salvar no MongoDB.

---

## 4. Exemplo Prático de Implementação (JavaScript)

Para conectar, use as bibliotecas `@stomp/stompjs` e `sockjs-client`.

```javascript
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const socketUrl = 'http://localhost:8080/ws';
let stompClient = null;

// 1. Função para conectar
function connect(username) {
    // Inicializa a conexão SockJS envolta pelo client STOMP
    stompClient = new Client({
        webSocketFactory: () => new SockJS(socketUrl),
        debug: (str) => console.log(str),
        reconnectDelay: 5000, // Tenta reconectar a cada 5 segundos se cair
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000
    });

    stompClient.onConnect = (frame) => {
        console.log('Conectado ao STOMP Broker!');

        // 2. Inscrever-se no tópico de mensagens do chat
        stompClient.subscribe('/topic/messages', (messageOutput) => {
            const message = JSON.parse(messageOutput.body);
            displayMessage(message);
        });

        // 3. Registrar o usuário conectado enviando uma mensagem JOIN
        stompClient.publish({
            destination: '/app/chat.addUser',
            body: JSON.stringify({
                sender: username,
                type: 'JOIN'
            })
        });
    };

    stompClient.onStompError = (frame) => {
        console.error('Erro STOMP:', frame.headers['message']);
        console.error('Detalhes:', frame.body);
    };

    stompClient.activate();
}

// 4. Função para enviar mensagem de texto
function sendMessage(username, textContent) {
    if (stompClient && stompClient.connected) {
        stompClient.publish({
            destination: '/app/chat.send',
            body: JSON.stringify({
                sender: username,
                content: textContent,
                type: 'CHAT'
            })
        });
    } else {
        console.error('Não é possível enviar a mensagem. Conexão inativa.');
    }
}

// 5. Exibir mensagens na interface
function displayMessage(message) {
    if (message.type === 'JOIN') {
        console.log(`${message.sender} entrou na sala.`);
    } else if (message.type === 'LEAVE') {
        console.log(`${message.sender} saiu da sala.`);
    } else {
        console.log(`[${message.sender}]: ${message.content}`);
    }
}
```

---

## 5. Boas Práticas e Tratamento de Erros

1. **Reconexão Automática**: Sempre defina a opção `reconnectDelay` no cliente STOMP. Se o servidor cair, o frontend tentará restabelecer a conexão sem intervenção do usuário.
2. **CORS no Servidor**: O backend está configurado com `setAllowedOriginPatterns("*")`, o que permite conexões de qualquer porta de desenvolvimento (ex: `localhost:5173` ou `localhost:3000`).
3. **Desconexão Limpa**: Embora o backend tenha um event listener de desconexão para gerenciar a saída do usuário (`LEAVE`) automaticamente quando a aba é fechada, é recomendável invocar `stompClient.deactivate()` explicitamente no frontend caso o usuário clique em um botão de "Sair" do chat.
