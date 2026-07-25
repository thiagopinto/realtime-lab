package io.github.thiagopinto.realtimelab.notification;

import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class AlertSchedulerService {

    private static final Logger logger = LoggerFactory.getLogger(AlertSchedulerService.class);

    private final NotificationService notificationService;
    private final Random random = new Random();

    // Listas de mensagens simulando uma arquitetura real em produção
    private final List<String> simulatedTitles = List.of(
            "Uso Elevado de Memória no Fargate",
            "Fila SQS com Atraso (DLQ Acionada)",
            "Deploy Contínuo Concluído com Sucesso",
            "Latência no Banco de Dados MongoDB",
            "Webhook do Parceiro sem Resposta (504 Timeout)",
            "Novo Nó Adicionado ao Cluster Fargate",
            "Falha temporária de autenticação via API",
            "Cache Redis Atualizado com Sucesso"
    );

    private final List<String> simulatedMessages = List.of(
            "O tempo de resposta ultrapassou o limiar de 450ms no serviço de processamento.",
            "A telemetria indicou estabilização automática das instâncias após o pico de carga.",
            "Um alerta foi emitido pelas regras de monitoramento da infraestrutura AWS.",
            "Verifique os logs do CloudWatch para mais detalhes sobre a execução do worker.",
            "O roteamento de tráfego foi reajustado automaticamente sem perda de pacotes."
    );

    public AlertSchedulerService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * @Scheduled(fixedRate = 5000) -> Executa este método automaticamente a cada 5 segundos (5000 ms).
     * Você pode usar @Scheduled(cron = "0 * * * * *") se quiser usar sintaxe Cron!
     */
    @Scheduled(fixedRate = 5000)
    public void generateRandomAlert() {
        // 1. Escolhe aleatoriamente o nível de gravidade do alerta
        SystemAlert.AlertType[] types = SystemAlert.AlertType.values();
        SystemAlert.AlertType randomType = types[random.nextInt(types.length)];

        // 2. Escolhe um título e uma mensagem aleatória das nossas listas
        String title = simulatedTitles.get(random.nextInt(simulatedTitles.size()));
        String message = simulatedMessages.get(random.nextInt(simulatedMessages.size()));

        // 3. Constrói o objeto de alerta
        SystemAlert alert = new SystemAlert();
        alert.setTitle(title);
        alert.setMessage(message);
        alert.setType(randomType);

        // 4. Delega ao serviço para salvar no MongoDB e disparar via SSE para o React!
        logger.debug("Robô agendador gerando alerta automático: [{}] {}", randomType, title);
        notificationService.broadcastAlert(alert);
    }
}