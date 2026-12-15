## Introduction ##
- This is a custom Filter that intercepts GET and POST graphql requests and log the response payload.
- Intended for Liferay DXP 7.4 U38 with compile time and runtime JDK 11.

## Setup Steps ##
- Set blockResponse to true or false as needed.
  - Both will log the real response, but setting it to true will not return the real response to the caller.
- Build the JAR.
- Deploy the JAR and confirm it starts as expected.

## Testing using a 'vanilla' Liferay DXP 7.4 U38 ##
Sample GET curl command based request for countries based on the URLs provided as Guest:
```
curl.exe -i --path-as-is "http://localhost:8080/o/;a/graphql?query=%7bcountries%28page%3a1%2cpageSize%3a1%29%7btotalCount%7d%7d"
```
Sample logging output:
- Note the HTTP 200 Response, where the Response payload contains {"exception":{"errno":401},"code":"Unauthorized"}
```
2026-12-15 16:40:55.571 INFO  [http-nio-8080-exec-3][CustomGraphQLFilter:65] GraphQL [GET /o/;a/graphql] | Request:  | Status: 200 | Response: {"errors":[{"message":"Exception while fetching data (/countries) : java.lang.SecurityException","locations":[],"errorType":"DataFetchingException","path":null,"extensions":{"exception":{"errno":401},"code":"Unauthorized"}}],"data":{"countries":null}}```
```
Sample GET curl command based request for countries based on the URLs provided, as valid user:
```
curl.exe -i -u test@liferay.com:xxxxxxx -X POST http://localhost:8080/o/graphql -H "Content-Type: application/json" -d "{\"query\":\"{ countries(page: 1, pageSize: 5) { totalCount items { id name a2 } } }\"}"
```
Sample logging output:
```
2026-12-15 16:42:34.413 INFO  [http-nio-8080-exec-10][CustomGraphQLFilter:65] GraphQL [POST /o/graphql] | Request: {"query":"{ countries(page: 1, pageSize: 5) { totalCount items { id name a2 } } }"} | Status: 200 | Response: {"data":{"countries":{"totalCount":247,"items":[{"id":20917,"name":"new-caledonia","a2":"NC"},{"id":20925,"name":"northern-mariana-islands","a2":"MP"},{"id":20507,"name":"ghana","a2":"GH"},{"id":21223,"name":"trinidad-tobago","a2":"TT"},{"id":21059,"name":"sao-tome-principe","a2":"ST"}]}}}
```

## Notes ##
- This is a ‘proof of concept’ that is being provided ‘as is’ without any support coverage or warranty.
- The creating and sharing of this ‘proof of concept’ should not be considered a recommendation to use it or an endorsement of the approach used by the ‘proof of concept’.
