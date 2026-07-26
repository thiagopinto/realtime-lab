# Guia de Integração - Chat em Tempo Real (WebSocket STOMP)

Este guia descreve em detalhes o fluxo de integração, os endpoints e as estruturas de payload para a funcionalidade de **Chat** da aplicação **realtime-lab**, utilizando a arquitetura de mensagens **STOMP** sobre **WebSockets** com fallback do **SockJS**.

---

## 1. Visão Geral do Protocolo e Conexão

O módulo de chat utiliza **WebSockets** encapsulado pelo protocolo **STOMP** (Simple Text Orientated Messaging Protocol). A biblioteca **SockJS** é usada para fornecer fallback de conexão HTTP caso o cliente ou o ambiente de rede não suporte WebSockets nativos.

* **Endpoint de Conexão (Handshake):** `http://localhost:8080/ws`
* **Prefixo de Envio (Destinos do Servidor):** `/app`
* **Prefixo de Subscrição Pública (Tópicos):** `/topic`
* **Prefixo de Subscrição Privada (Filas):** `/user` ou destinos diretos `/queue/private`

> [!IMPORTANT]
> A configuração do backend exige o uso do fallback **SockJS**. Certifique-se de configurar a fábrica do cliente WebSocket para usar o `SockJS` apontando para o endpoint de conexão `/ws`.

---

## 2. Endpoints e Destinos STOMP

### 2.1. Destinos de Assinatura (Subscribe)
Para escutar as mensagens, o cliente frontend deve assinar os seguintes destinos:

* **Público:** `/topic/messages`
  * Recebe todas as mensagens públicas da sala (mensagens de chat gerais e eventos de entrada/saída de usuários).
* **Privado:** `/queue/private/{username}`
  * Recebe mensagens privadas enviadas diretamente ao usuário `{username}`.
  * O remetente também recebe uma cópia de suas mensagens privadas enviadas neste mesmo destino para sincronizar sua tela local.

### 2.2. Destinos de Envio (Publish)
Para enviar dados ao servidor, publique no destino com o prefixo `/app`:

* **Registrar Usuário:** `/app/chat.addUser`
  * Deve ser enviado imediatamente após estabelecer a conexão para registrar a identidade do usuário na sessão WebSocket.
* **Enviar Mensagem:** `/app/chat.send`
  * Envia uma mensagem de chat. Pode ser pública (se o campo `recipient` for nulo ou vazio) ou privada (se `recipient` contiver o nome do destinatário).

---

## 3. Modelo de Payload (Estruturas de Dados)

As payloads enviadas e recebidas devem seguir a estrutura da classe `ChatMessage` serializada em JSON:

### Atributos do Objeto `ChatMessage`

| Atributo | Tipo | Descrição |
| :--- | :--- | :--- |
| `id` | `String` | Identificador único gerado automaticamente pelo MongoDB no servidor. |
| `sender` | `String` | Nome/Username de quem enviou a mensagem (Obrigatório). |
| `recipient` | `String` | Nome/Username do destinatário (Opcional, preencher apenas para mensagens privadas). |
| `content` | `String` | Texto da mensagem (Opcional, relevante apenas se o tipo for `CHAT`). |
| `type` | `String` | Tipo do evento: `JOIN` (entrada), `CHAT` (conversa) ou `LEAVE` (saída). |
| `timestamp` | `String` | Data/hora de criação no formato ISO-8601, gerada automaticamente pelo servidor. |

### Exemplos de Payload JSON

#### Evento de Entrada (`JOIN`)
```json
{
  "sender": "thiago",
  "type": "JOIN"
}
```

#### Mensagem Pública (`CHAT`)
```json
{
  "sender": "thiago",
  "content": "Olá a todos na sala pública!",
  "type": "CHAT"
}
```

#### Mensagem Privada (`CHAT`)
```json
{
  "sender": "thiago",
  "recipient": "maria",
  "content": "Olá Maria, esta mensagem é privada.",
  "type": "CHAT"
}
```

---

## 4. Diagrama de Fluxo (Ciclo de Vida da Conexão)

O diagrama abaixo ilustra a conexão, subscrição, troca de mensagens (públicas e privadas) e desconexão.

```mermaid
sequenceDiagram
    autonumber
    participant Cliente as Frontend (STOMP Client)
    participant Servidor as Backend (Spring Boot)
    participant DB as MongoDB

    Note over Cliente, Servidor: 1. Estabelecendo Conexão e Registro
    Cliente->>Servidor: Conectar em "/ws" (usando SockJS)
    Servidor-->>Cliente: Conexão Concluída (Session ID)
    
    Cliente->>Servidor: Inscrever-se em "/topic/messages" (Mensagens Públicas)
    Cliente->>Servidor: Inscrever-se em "/queue/private/thiago" (Mensagens Privadas)
    
    Cliente->>Servidor: Publicar em "/app/chat.addUser" com payload { sender: "thiago", type: "JOIN" }
    Servidor->>Servidor: Armazena username "thiago" na sessão WebSocket
    Servidor->>DB: Salva mensagem JOIN no MongoDB
    Servidor-->>Cliente: Transmite para todos no "/topic/messages" a mensagem JOIN

    Note over Cliente, Servidor: 2. Troca de Mensagens Públicas
    Cliente->>Servidor: Publicar em "/app/chat.send" com payload { sender: "thiago", content: "Olá!", type: "CHAT" }
    Servidor->>DB: Salva mensagem CHAT no MongoDB
    Servidor-->>Cliente: Transmite para todos no "/topic/messages" a mensagem CHAT

    Note over Cliente, Servidor: 3. Troca de Mensagens Privadas
    Cliente->>Servidor: Publicar em "/app/chat.send" com payload { sender: "thiago", recipient: "maria", content: "Segredo", type: "CHAT" }
    Servidor->>DB: Salva mensagem CHAT privada no MongoDB
    Servidor-->>Cliente: Envia para "/queue/private/maria" (Para a destinatária)
    Servidor-->>Cliente: Envia para "/queue/private/thiago" (Cópia para o remetente)

    Note over Cliente, Servidor: 4. Desconexão
    Cliente-xServidor: Fecha a aba/conexão WebSocket
    Servidor->>Servidor: EventListener captura encerramento
    Servidor->>DB: Salva mensagem LEAVE no MongoDB
    Servidor-->>Cliente: Transmite para todos no "/topic/messages" a mensagem LEAVE
```

---

## 5. Exemplo de Implementação (JavaScript / React)

Abaixo está uma implementação base em JavaScript usando `@stomp/stompjs` e `sockjs-client`:

```javascript
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';

const SOCKET_URL = 'http://localhost:8080/ws';
let stompClient = null;

export function initChat(username, onMessageReceived) {
    // 1. Instanciar e configurar o STOMP Client
    stompClient = new Client({
        webSocketFactory: () => new SockJS(SOCKET_URL),
        debug: (str) => console.log(`[STOMP Debug] ${str}`),
        reconnectDelay: 5000, // Tenta reconectar a cada 5s se cair
        heartbeatIncoming: 4000,
        heartbeatOutgoing: 4000
    });

    stompClient.onConnect = (frame) => {
        console.log('Conectado com sucesso ao STOMP Broker!');

        // 2. Inscrever-se no tópico de mensagens públicas
        stompClient.subscribe('/topic/messages', (messageOutput) => {
            const message = JSON.parse(messageOutput.body);
            onMessageReceived(message);
        });

        // 3. Inscrever-se na fila privada de mensagens
        stompClient.subscribe(`/queue/private/${username}`, (messageOutput) => {
            const message = JSON.parse(messageOutput.body);
            onMessageReceived(message);
        });

        // 4. Anunciar entrada (JOIN)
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
        console.error('Detalhes adicionais:', frame.body);
    };

    stompClient.activate();
}

// 5. Enviar mensagem (Pública ou Privada)
export function sendChatMessage(sender, content, recipient = null) {
    if (stompClient && stompClient.connected) {
        const payload = {
            sender: sender,
            content: content,
            type: 'CHAT'
        };
        
        if (recipient && recipient.trim() !== "") {
            payload.recipient = recipient.trim();
        }

        stompClient.publish({
            destination: '/app/chat.send',
            body: JSON.stringify(payload)
        });
    } else {
        console.error('Falha ao enviar: Conexão STOMP não estabelecida.');
    }
}

// 6. Desconexão Limpa
export function disconnectChat() {
    if (stompClient !== null) {
        stompClient.deactivate();
        console.log('Desconectado do STOMP Broker.');
    }
}
```

---

## 6. Boas Práticas e Tratamentos

1. **Reconexão Automática**: Sempre utilize a propriedade `reconnectDelay` para reatar a sessão caso ocorra queda temporária de rede ou reinicialização do servidor.
2. **Registro Imediato**: Envie o evento `JOIN` assim que receber o callback `onConnect`. Sem isso, a sessão HTTP associada no Spring Boot pode não mapear o username correspondente se o cliente tentar fechar sem aviso.
3. **Desconexão Manual**: Sempre invoque o fechamento explícito (`deactivate()`) quando o usuário sair do sistema para otimizar os recursos do servidor e propagar a saída de forma limpa.
