# Land Routing Service (Spring Boot)

Computes a land border route between two countries identified by `cca3` using the borders dataset from:
`https://raw.githubusercontent.com/mledoze/countries/master/countries.json`.

## Requirements

- Java 17+
- Maven 3.9+

## Build & Test

```bash
mvn clean test
```

## Run

```bash
mvn spring-boot:run
```

By default the service starts on `http://localhost:8080`.

## API

### `GET /routing/{origin}/{destination}`

Returns a shortest route (fewest land border crossings) as JSON:

```json
{ "route": ["CZE", "AUT", "ITA"] }
```

- Unknown `cca3` - HTTP 400
- No land route - HTTP 400
- `origin == destination` - `{ "route": ["XXX"] }`

## Examples

```bash
curl "http://localhost:8080/routing/CZE/ITA"
```
