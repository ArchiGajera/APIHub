# API contracts (/api/v1)
Errors: {timestamp,status,error,message,path,correlationId}. Lists: ?page&size&sort -> {items,page,size,total}.
| Group | Routes | Access |
|---|---|---|
| auth | POST register{name,email,password,role}, login{email,password}->{accessToken,user}, refresh, logout, password{currentPassword,newPassword}; GET/PATCH me | public / signed in |
| organizations | POST, GET, GET/PUT {id}, POST {id}/members | members |
| apis | CRUD; {id}/publish, unpublish, versions, endpoints, openapi, documentation, plans | owning provider |
| marketplace | GET apis, apis/{id}, apis/{id}/documentation, categories, featured; GET /plans | public |
| subscriptions | POST /apis/{id}/subscribe; GET, GET {id}, POST {id}/cancel | consumer |
| api-keys | POST{subscriptionId,expiresAt?}->{key once}; GET; POST {id}/revoke | owner |
| analytics | consumer, provider, admin, usage, performance (?from&to) | by role |
| notifications | GET; PATCH {id}/read | owner |
| admin | users, users/{id}/status, apis, apis/{id}/approval, audit-logs | admin |

Publishing: DRAFT -> PENDING -> PUBLISHED or REJECTED; SUSPENDED by admin.
Gateway: GET/POST/PUT/PATCH/DELETE /gateway/{slug}/{version}/** with X-API-Key.
