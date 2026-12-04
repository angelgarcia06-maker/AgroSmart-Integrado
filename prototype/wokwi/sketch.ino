// AgroSmart - estacion virtual con parcelas y umbrales por MQTT.
// DATOS SIMULADOS. No controla una bomba ni valida condiciones agronomicas.
#include <Arduino.h>
#include <Wire.h>
#include <WiFi.h>
#include <PubSubClient.h>
const uint8_t LCD = 0x27;
const int POT30=34, POT60=35, GREEN=25, YELLOW=26, RED=27, BUZZER=4;
const int buttons[] = {18,19,23,17};
const char* modes[] = {"MANUAL","NORMAL","BAJA","CRITICA"};
int mode=0, previousState=-1;
volatile int requestedMode=-1;
void IRAM_ATTR normalPressed(){requestedMode=1;}
void IRAM_ATTR lowPressed(){requestedMode=2;}
void IRAM_ATTR criticalPressed(){requestedMode=3;}
void IRAM_ATTR manualPressed(){requestedMode=0;}
unsigned long lastSample=0,lastPrint=0,lastButton=0;
float h30=32.5,h60=30.0;

const char* MQTT_HOST = "broker.hivemq.com";
const uint16_t MQTT_PORT = 1883;
const char* MQTT_TOPIC = "agrosmart/480870245162689537/telemetry/v2";
const char* CONFIG_TOPIC = "agrosmart/480870245162689537/config/v2";
const char* SCENARIO_TOPIC = "agrosmart/480870245162689537/scenario/v2";
const unsigned long MQTT_RETRY_MS = 5000;
const unsigned long TELEMETRY_MS = 1500;
WiFiClient wifiClient;
PubSubClient mqtt(wifiClient);
char mqttClientId[24];
unsigned long lastMqttAttempt = 0;
bool wifiConnected = false;

char plotId[13] = "P-01";
char revision[33] = "";
char binding[33] = "";
int baselinePot30 = 0, baselinePot60 = 0;
bool hold30 = false, hold60 = false;
const int POT_MOVEMENT = 8;
double min30 = 28.0, max30 = 42.0, min60 = 26.0, max60 = 40.0;
unsigned long configChangedAt = 0;
char scenarioCommandId[17] = "";
unsigned long scenarioAckUntil = 0;

int scenarioMode(const char* name) {
  for (int i = 0; i < 4; i++) {
    if (strcmp(name, modes[i]) == 0) return i;
  }
  return -1;
}

// Formato: revision|binding|parcela|MODO|commandId
// Solo se acepta si la revision, el binding y la parcela coinciden con la
// configuracion activa. La confirmacion se envia en la telemetria siguiente.
void applyScenario(char* topic, byte* payload, unsigned int length) {
  char command[128];
  if (strcmp(topic, SCENARIO_TOPIC) != 0 || length == 0 || length >= sizeof(command)) return;
  memcpy(command, payload, length);
  command[length] = '\0';

  char nextRevision[33], nextBinding[33], nextPlot[13], nextMode[16], nextCommand[17];
  int consumed = 0;
  const int fields = sscanf(command, "%32[0-9a-f]|%32[0-9a-f]|%12[A-Z0-9-]|%15[A-Z]|%16[0-9a-f]%n",
    nextRevision, nextBinding, nextPlot, nextMode, nextCommand, &consumed);
  if (fields != 5 || consumed != length) return;
  if (strlen(nextRevision) != 32 || strlen(nextBinding) != 32 ||
      strlen(nextCommand) != 16) return;
  if (!revision[0] || strcmp(revision, nextRevision) != 0) return;
  if (strcmp(binding, nextBinding) != 0 || strcmp(plotId, nextPlot) != 0) return;

  const int chosen = scenarioMode(nextMode);
  if (chosen < 0) return;

  strcpy(scenarioCommandId, nextCommand);
  scenarioAckUntil = millis() + 4000;
  requestedMode = chosen;
  Serial.printf("Escenario %s solicitado (%s)\n", nextMode, scenarioCommandId);
}

void applyConfiguration(char* topic, byte* payload, unsigned int length) {
  char command[256];
  if (strcmp(topic, CONFIG_TOPIC) != 0 || length == 0 || length >= sizeof(command)) return;
  memcpy(command, payload, length);
  command[length] = '\0';

  char nextRevision[33], nextBinding[33], nextPlot[13];
  double nextMin30, nextMax30, nextMin60, nextMax60, initial30, initial60;
  int consumed = 0;
  const int fields = sscanf(command, "%32[0-9a-f]|%32[0-9a-f]|%12[A-Z0-9-]|%lf|%lf|%lf|%lf|%lf|%lf%n",
    nextRevision, nextBinding, nextPlot, &nextMin30, &nextMax30, &nextMin60, &nextMax60,
    &initial30, &initial60, &consumed);
  if (fields != 9 || consumed != length || strlen(nextRevision) != 32 || strlen(nextBinding) != 32) return;
  if (!(nextMin30 >= 0 && nextMin30 < nextMax30 && nextMax30 <= 100 &&
        nextMin60 >= 0 && nextMin60 < nextMax60 && nextMax60 <= 100 &&
        initial30 >= 0 && initial30 <= 100 && initial60 >= 0 && initial60 <= 100)) return;
  if (strcmp(revision, nextRevision) == 0) return;

  if (strcmp(binding, nextBinding) != 0 || strcmp(plotId, nextPlot) != 0) {
    strcpy(binding, nextBinding);
    mode = 0;
    requestedMode = -1;
    previousState = -1;
    noTone(BUZZER);
    h30 = initial30;
    h60 = initial60;
    baselinePot30 = analogRead(POT30);
    baselinePot60 = analogRead(POT60);
    hold30 = true;
    hold60 = true;
    Serial.printf("Parcela %s iniciada desde la app: %.1f / %.1f\n", nextPlot, h30, h60);
  }
  strcpy(plotId, nextPlot);
  strcpy(revision, nextRevision);
  min30 = nextMin30;
  max30 = nextMax30;
  min60 = nextMin60;
  max60 = nextMax60;
  configChangedAt = millis();
  Serial.printf("Configuracion aplicada a %s: 30 cm %.2f-%.2f / 60 cm %.2f-%.2f\n",
    plotId, min30, max30, min60, max60);
}

void handleMqttMessage(char* topic, byte* payload, unsigned int length) {
  if (strcmp(topic, CONFIG_TOPIC) == 0) {
    applyConfiguration(topic, payload, length);
  } else if (strcmp(topic, SCENARIO_TOPIC) == 0) {
    applyScenario(topic, payload, length);
  }
}

void serviceMqtt() {
  if (WiFi.status() != WL_CONNECTED) {
    if (wifiConnected) Serial.println("Wi-Fi desconectado");
    wifiConnected = false;
    return;
  }

  const unsigned long now = millis();
  if (!wifiConnected) {
    wifiConnected = true;
    lastMqttAttempt = now - MQTT_RETRY_MS;
    Serial.print("Wi-Fi conectado. IP: ");
    Serial.println(WiFi.localIP());
  }

  if (mqtt.connected()) {
    mqtt.loop();
  } else if (now - lastMqttAttempt >= MQTT_RETRY_MS) {
    lastMqttAttempt = now;
    if (mqtt.connect(mqttClientId)) {
      if (!mqtt.subscribe(CONFIG_TOPIC, 1)) {
        Serial.println("No se pudo suscribir a la configuracion");
        mqtt.disconnect();
        return;
      }
      if (!mqtt.subscribe(SCENARIO_TOPIC, 1)) {
        Serial.println("No se pudo suscribir a los escenarios");
        mqtt.disconnect();
        return;
      }
      Serial.printf("MQTT conectado a %s:%u\n", MQTT_HOST, MQTT_PORT);
    } else {
      Serial.printf("Error MQTT: %d. Se reintentara.\n", mqtt.state());
    }
  }
}

void expander(uint8_t value) {
  Wire.beginTransmission(LCD); Wire.write(value | 0x08); Wire.endTransmission();
}
void nibble(uint8_t value) {
  expander(value); expander(value | 0x04); delayMicroseconds(2);
  expander(value & ~0x04); delayMicroseconds(50);
}
void lcdByte(uint8_t value, bool data=false) {
  uint8_t rs=data?1:0;
  nibble((value & 0xf0)|rs); nibble(((value<<4)&0xf0)|rs);
}
void lcdBegin() {
  delay(50);
  nibble(0x30);delay(5);nibble(0x30);delay(5);nibble(0x30);nibble(0x20);
  lcdByte(0x28);lcdByte(0x0c);lcdByte(0x06);lcdByte(0x01);delay(3);
}
void line(int row,const char* text) {
  const uint8_t offsets[]={0x00,0x40,0x14,0x54};
  lcdByte(0x80|offsets[row]);
  bool ended=false;
  for(int i=0;i<20;i++) { if(!ended && text[i]==0) ended=true; lcdByte(ended?' ':text[i],true); }
}
int level(double humidity, double minimum, double maximum) {
  if (humidity < minimum - 4.0) return 3;
  if (humidity < minimum) return 2;
  return humidity > maximum ? 1 : 0;
}
const char* state(int value) {
  const char* states[] = {"NORMAL", "ALTA", "BAJA", "CRITICA"};
  return states[value];
}
void choose(int chosen) {
  mode=chosen;
  hold30 = false;
  hold60 = false;
  Serial.print("MODO: "); Serial.println(modes[mode]);
}
void setup() {
  Serial.begin(115200);
  analogReadResolution(12);
  for(int pin:buttons) pinMode(pin,INPUT_PULLUP);
  attachInterrupt(18,normalPressed,FALLING);
  attachInterrupt(19,lowPressed,FALLING);
  attachInterrupt(23,criticalPressed,FALLING);
  attachInterrupt(17,manualPressed,FALLING);
  pinMode(GREEN,OUTPUT);pinMode(YELLOW,OUTPUT);pinMode(RED,OUTPUT);pinMode(BUZZER,OUTPUT);
  Wire.begin(21,22);lcdBegin();
  Serial.println("AGROSMART | ESTACION VIRTUAL | DATOS SIMULADOS");
  Serial.println("Controles: NORMAL / BAJA / CRITICA / MANUAL.");
  Serial.println("Manual: deslice H30 y H60. La app envia los umbrales por parcela.");
  Serial.println("Comandos serie: n=normal, b=baja, c=critica, m=manual.");
  snprintf(mqttClientId, sizeof(mqttClientId), "agrosmart-%08lx",
    static_cast<unsigned long>(esp_random()));
  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setSocketTimeout(2);
  mqtt.setBufferSize(512);
  mqtt.setCallback(handleMqttMessage);
  WiFi.mode(WIFI_STA);
  WiFi.setAutoReconnect(true);
  Serial.println("Conectando a Wokwi-GUEST...");
  WiFi.begin("Wokwi-GUEST", "", 6);
}
void loop() {
  serviceMqtt();
  if(requestedMode>=0) { int chosen=requestedMode; requestedMode=-1; choose(chosen); }
  while(Serial.available()) {
    char c=Serial.read();
    if(c=='n') choose(1); if(c=='b') choose(2); if(c=='c') choose(3); if(c=='m') choose(0);
  }
  if(millis()-lastSample<300) return;
  lastSample=millis();
  if(mode==0) {
    const int raw30 = analogRead(POT30);
    const int raw60 = analogRead(POT60);
    if (abs(raw30 - baselinePot30) >= POT_MOVEMENT) hold30 = false;
    if (abs(raw60 - baselinePot60) >= POT_MOVEMENT) hold60 = false;
    if (!hold30) h30 = raw30 * 100.0 / 4095.0;
    if (!hold60) h60 = raw60 * 100.0 / 4095.0;
  } else if(mode==1) {h30=32.5;h60=30.0;}
  else if(mode==2) {h30=26.0;h60=24.0;}
  else {h30=22.0;h60=20.0;}
  const double reading30 = round(h30 * 10.0) / 10.0;
  const double reading60 = round(h60 * 10.0) / 10.0;
  const int s30 = level(reading30, min30, max30);
  const int s60 = level(reading60, min60, max60);
  const int worst = max(s30, s60);
  digitalWrite(GREEN, worst == 0);
  digitalWrite(YELLOW, worst == 1 || worst == 2);
  digitalWrite(RED, worst == 3);
  if (worst == 3 && previousState != 3) tone(BUZZER, 1600, 160);
  previousState = worst;

  char text[40];
  snprintf(text, sizeof(text), "AGROSMART %s", plotId); line(0, text);
  snprintf(text, sizeof(text), "30cm %5.1f%% %-7s", reading30, state(s30)); line(1, text);
  snprintf(text, sizeof(text), "60cm %5.1f%% %-7s", reading60, state(s60)); line(2, text);
  if (!revision[0]) {
    line(3, "ESPERANDO A LA APP");
  } else {
    const bool deep = ((millis() - configChangedAt) / 2500) % 2;
    snprintf(text, sizeof(text), "%dcm %.1f-%.1f%%", deep ? 60 : 30,
      deep ? min60 : min30, deep ? max60 : max30);
    line(3, text);
  }
  if (millis() - lastPrint >= TELEMETRY_MS) {
    lastPrint = millis();
    char payload[320];
    char scenarioField[48] = "";
    if (scenarioCommandId[0] && (int32_t)(millis() - scenarioAckUntil) < 0) {
      snprintf(scenarioField, sizeof(scenarioField),
        ",\"scenarioCommandId\":\"%s\"", scenarioCommandId);
    }
    snprintf(payload, sizeof(payload),
      "{\"station\":\"AGROSMART-DEMO-01\",\"simulated\":true,\"plotId\":\"%s\",\"revision\":\"%s\","
      "\"h30\":%.1f,\"h60\":%.1f,\"state30\":\"%s\",\"state60\":\"%s\",\"mode\":\"%s\"%s}",
      plotId, revision, reading30, reading60, state(s30), state(s60), modes[mode], scenarioField);
    Serial.println(payload);
    if (mqtt.connected()) {
      if (mqtt.publish(MQTT_TOPIC, payload)) {
        Serial.printf("MQTT publicado en %s\n", MQTT_TOPIC);
      } else {
        Serial.println("Error al publicar telemetria MQTT");
      }
    }
  }
}
