# МойСклад

## Сборка

```shell
$ docker compose build
```

## Запуск

> [!IMPORTANT]
> Перед запуском необходимо создать файл `.env` в корне проекта:
> ```dotenv
> MASTER_POSTGRES_DB=moysklad-app
> MASTER_POSTGRES_USER=postgres
> MASTER_POSTGRES_PASSWORD=qwerty123
> 
> SHARD0_POSTGRES_DB=moysklad-shard0
> SHARD0_POSTGRES_USER=postgres
> SHARD0_POSTGRES_PASSWORD=qwerty123
> 
> SHARD1_POSTGRES_DB=moysklad-shard1
> SHARD1_POSTGRES_USER=postgres
> SHARD1_POSTGRES_PASSWORD=qwerty123
> 
> SPRING_PROFILES_ACTIVE=prod
>
> MS_TOKEN_ENCRYPTION_KEY=EdSBqYIvXIhJgtg6NCjdnVC5f+4riZxhw1IQf/dDPNQ=
> ```
>
> `MS_TOKEN_ENCRYPTION_KEY` можно сгенерировать следующей командой:
> ```shell
> $ openssl rand -base64 32
> ```

```shell
$ docker compose up
```
