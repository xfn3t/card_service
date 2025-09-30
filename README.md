# Card Service 

Spring Boot сервис для управления банковскими картами, переводами и пользователями с JWT-аутентификацией и многоуровневой безопасностью.

## 🚀 Быстрый старт

### Предварительные требования

- Docker и Docker Compose
- Java 17 или выше
- Maven 3.8+

### Настройка и запуск

1. **Создайте файл окружения** (`.env.dev`):
```env
# База данных
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/carddb
SPRING_DATASOURCE_USERNAME=card
SPRING_DATASOURCE_PASSWORD=cardpass

# JWT Configuration
APP_JWT_SECRET=your-jwt-secret-key-here-minimum-64-chars
APP_JWT_ACCESS_EXP_MS=3600000
APP_JWT_REFRESH_EXP_MS=2592000000

# Encryption
APP_ENC_MASTER=your-32-character-encryption-master-key

# Ports
SERVER_PORT=8080
```

2. **Запустите приложение**:
```bash
docker-compose --env-file .env.dev up --build -d
```

Приложение будет доступно по адресу `http://localhost:8080`

## 📁 Архитектура проекта

```
cardservice/
├── src/main/java/ru/em/cardservice/
│   ├── config/           # Конфигурационные классы
│   ├── controller/       # REST контроллеры
│   ├── service/          # Бизнес-логика
│   ├── repository/       # Data access layer
│   ├── entity/          # JPA сущности
│   ├── dto/             # Data Transfer Objects
│   ├── security/        # JWT и security конфиг
│   └── util/            # Утилиты
├── src/main/resources/
│   ├── db/migration/    # Liquibase changelogs
│   └── application.yaml # Основной конфиг
```

## 🔧 Ключевые особенности реализации

### 🛡️ Система безопасности

**Аутентификация JWT:**
- Stateless аутентификация с использованием JWT токенов
- Access token (1 час) + Refresh token (30 дней)
- Ролевая авторизация (ADMIN, USER)
- Шифрование паролей с BCrypt

**Конфигурация безопасности:**
```java
// Stateless session management
.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

// JWT фильтр для всех запросов
.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
```

### 💳 Защита данных карт

**Безопасность PAN (Primary Account Number):**
- **Шифрование**: AES-GCM шифрование для хранения PAN
- **Хэширование**: SHA-256 хэширование для обнаружения дубликатов
- **Маскирование**: Отображение только последних 4 цифр (**** **** **** 1234)
- **Валидация**: Алгоритм Луна для проверки валидности номеров карт

**Ключевые меры безопасности:**
```java
// PAN никогда не хранится в открытом виде
card.setPanEncrypted(panCryptoService.encrypt(req.getPan()));
card.setPanHash(panCryptoService.hashPan(req.getPan()));

// Автогенерация номеров карт с проверкой Луна
String generatedPan = panCryptoService.generateValidCardNumber();
```

### 👥 Многоуровневая система доступа

**Роли пользователей:**
- **ADMIN**: Полный доступ к системе, создание карт, управление пользователями
- **USER**: Управление личными картами, переводы, операции с профилем

**Ролевые endpoint:**
- Пользовательские: `/api/cards`, `/api/transfers`
- Админские: `/api/users`, `/api/cards/admin/**`

### 🔄 Система транзакций

**Особенности переводов:**
- Валидация баланса и атомарные обновления
- Переводы только между картами одного владельца
- Требование активного статуса карт
- Полное аудит-логирование

**Плановые операции:**
```java
// Ежедневная проверка просроченных карт в полночь
@Scheduled(cron = "0 0 0 * * *")
public void markExpiredCards() {
    // Автоматически помечает просроченные карты
}
```

### 🗄️ Работа с базой данных

**Миграции Liquibase:**
- Версионирование схемы базы данных
- Начальное заполнение данных (роли, статусы карт)
- Оптимизация индексов для частых запросов

**Ключевые сущности:**
- `User` + `Role` (Many-to-Many)
- `Card` + `CardStatus` (Many-to-One)
- `Transfer` (с полями аудита)
- `RefreshToken` для обновления JWT

## 🎯 Обзор API

### Аутентификация
- `POST /api/auth/register` - Регистрация пользователя
- `POST /api/auth/login` - Генерация JWT токенов
- `POST /api/auth/refresh` - Обновление токена
- `POST /api/auth/change-password` - Смена пароля

### Управление картами
- `GET /api/cards` - Карты пользователя (пагинация/фильтры)
- `POST /api/cards/{id}/request-block` - Запрос на блокировку
- `POST /api/cards` - Создание карты (только ADMIN)
- `PUT /api/cards/{id}` - Обновление карты (только ADMIN)

### Операции перевода
- `POST /api/transfers` - Выполнение переводов
- `GET /api/transfers` - История переводов

### Администрирование
- `GET /api/users/{id}` - Детали пользователя (ADMIN)
- Endpoint управления статусами карт

## ⚙️ Конфигурация

### Настройки приложения
```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}
  jpa:
    hibernate:
      ddl-auto: none
  liquibase:
    change-log: classpath:db/migration/db.changelog-master.yaml
```

### Архитектура Docker Compose
```yaml
services:
  app:
    build: .
    depends_on:
      - db
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/carddb
  db:
    image: postgres:15-alpine
    environment:
      - POSTGRES_DB=carddb
      - POSTGRES_USER=card
      - POSTGRES_PASSWORD=cardpass
```

## 🧪 Тестирование

**Интеграция Test Containers:**
- PostgreSQL тестовый контейнер для интеграционных тестов
- MockMvc для тестирования контроллеров
- Кастомный security context для аутентифицированного тестирования

**Запуск тестов:**
```bash
./mvnw test
```

## 🔍 Особенности для проверки кода

### 1. Безопасность данных карт
- **Шифрование PAN**: AES-GCM с использованием мастер-ключа из переменных окружения
- **Дубликаты карт**: Хэширование SHA-256 для предотвращения дублирования номеров
- **Маскирование**: В ответах всегда возвращаются только последние 4 цифры

### 2. Многоуровневая аутентификация
- **JWT + Refresh Tokens**: Stateless подход с возможностью обновления
- **Ролевая модель**: Четкое разделение ADMIN/USER прав
- **Security Context**: Интеграция с Spring Security аннотациями

### 3. Система статусов карт
```java
// Автоматическое управление статусами
- ACTIVE → BLOCK_REQUESTED → BLOCKED
- Автоматический переход в EXPIRED по дате
```

### 4. Транзакционная целостность
- **Переводы**: Атомарные операции списания/зачисления
- **Валидация**: Проверка принадлежности карт одному пользователю
- **Баланс**: Гарантия достаточности средств

### 5. Обработка ошибок
- **Глобальный обработчик**: Единый формат ошибок (Problem Details RFC)
- **Логирование в БД**: Сохранение ошибок с traceId для диагностики
- **Валидация**: Автоматическая валидация DTO с понятными сообщениями

### 6. Пагинация и фильтрация
- **Specification Pattern**: Гибкая фильтрация карт по множеству параметров
- **Универсальная пагинация**: Стандартизированный подход для всех endpoint

## 📊 Доменная модель

### Статусы карт
| Статус | Описание | Кто может изменить |
|--------|-----------|-------------------|
| ACTIVE | Активная карта | SYSTEM, ADMIN |
| BLOCK_REQUESTED | Запрошена блокировка | USER |
| BLOCKED | Заблокирована | ADMIN |
| EXPIRED | Просрочена | SYSTEM |

### Роли пользователей
| Роль | Доступ | Описание |
|------|--------|----------|
| USER | Собственные карты, переводы | Основной пользователь |
| ADMIN | Все пользователи и карты | Администратор системы |

## 🚀 Рекомендации для продакшена

- **Управление секретами**: Внешнее хранение JWT и encryption ключей
- **Оптимизация БД**: Пересмотр стратегии индексирования для больших данных
- **Rate Limiting**: Внедрение для endpoint аутентификации
- **Мониторинг**: Улучшение логирования и сбора метрик

## 📚 Документация API

После запуска, доступна Swagger UI:
```
http://localhost:8080/v3/swagger-ui.html
```

Полная спецификация OpenAPI:
```
http://localhost:8080/v3/api-docs
```
