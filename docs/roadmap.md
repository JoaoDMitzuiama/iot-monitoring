# Roadmap de profissionalizacao

## Ambiente e qualidade

- [x] Adicionar Docker Compose para Mosquitto e InfluxDB.
- [x] Permitir desativar conexao MQTT em testes de contexto.
- [x] Definir propriedades isoladas para testes Spring.
- [ ] Parametrizar broker MQTT no agente Go por variavel de ambiente.
- [ ] Criar testes unitarios para serializacao da telemetria.
- [ ] Validar payload antes da persistencia no InfluxDB.
- [ ] Adicionar testes do controller e do fluxo de ingestao.

## Demonstracao

- [ ] Criar simulador independente de sensores.
- [ ] Adicionar dados de demonstracao para CPU, memoria, disco e GPU.
- [ ] Adicionar alerta configuravel para valores anormais.
- [ ] Capturar screenshots do dashboard.
- [ ] Gravar video curto do fluxo completo.

## Entrega

- [ ] Adicionar containers do backend e dashboard ao Compose.
- [ ] Configurar CI para Go, Java e React.
- [ ] Revisar README depois que o ambiente completo funcionar com um comando.
- [ ] Criar release `v1.0`.

