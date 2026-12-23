using DotNetEnv;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.Caching.Memory;
using Microsoft.IdentityModel.Tokens;
using sport_app_server.Models;
using System.IdentityModel.Tokens.Jwt;
using System.Security.Claims;
using System.Text;

namespace sport_app_server
{
    public record LoginRecord(string Login, string Email, string Password, string? Phone, string? EmailCode);
    public record LoginAnswer(string RefreshToken);
    public record EmailConfirmRequest(string Login, string Email);
    public record ForgotPasswordRequest(string Email, string Phone, string Login);
    public record ForgotPasswordCodeRequest(string Email, string Phone, string Login, string CodeToken, string EmailCode);
    public record ForgotPasswordResetRequest(string Email, string Phone, string Login, string ResetPasswordToken, string NewPassword);
    public record CodeTokenAnswer(string CodeToken);
    public record ResetPasswordTokenAnswer(string ResetPasswordToken);
    public record RefreshTokenRequest(string RefreshToken);
    public record RefreshTokenAnswer(string JWT, string RefreshToken);
    public record LogoutRequest(string RefreshToken);
    public record UserInfoChangeRequest(string? NewLogin, string? NewNickname, string? NewEmail, string? EmailCode, string? NewPhone, string? NewPassword, int? Weight, int? Height);
    public record EmailChangeRequest(string NewEmail);
    public record PartnerRequest(string Name, string Logo, string ContactName, string ContactEmail, string ContactPhone);
    public record TagsRequest(string Code, string Name);
    public record SurveyRequest(List<int>? RecommendedTagsId, List<int>? ExcludedTagsId, int? Weight, int? Height, string? Goal);
    public record GoalRequst(string Goal);
    public record TagsRequst(List<int>? TagsId);
    public record ExerciseRequest(string Name, string Description, string Animation, float DefaultCalories, int Reward);
    public record TaskRequest(string Name, string Description, int EstimatedDurationMinutes, string CoverImage);
    public record ExerciseInTaskRequest(int ExerciseId, int Repeats);
    public record TagsInTasksRequest(List<int> TagIds);
    public record TaskTagsAnswer(List<int> TagIds);
    public record CategoryRequest(string Name, string Icon);
    public record CategoryAnswer(int Id, string Name, string Icon);
    public record ItemRequest(int? PartnerId, int? CategoryId, string Name, int? Price, bool? IsConsumable);
    public record ItemAnswer(Guid Id, int PartnerId, int CategoryId, string Name, int Price, bool IsConsumable);
    public record PromocodeRequest(Guid? ItemId, string Code, string Status);
    public record PromocodeAnswer(Guid Id, Guid ItemId, string Code, string Status, Guid? ClaimedByUserId, DateTime? ClaimedAt);
    public record BuyRequest(string IdempotencyKey);
    public record BuyAnswer(string Name, string Promocode, DateTime? ClaimedAt);
    public record ExerciseProgress(int ExerciseId, string ExersiceStatus);
    public record ProgressRecord(List<ExerciseProgress> ExerciseList);
    public record ExerciseProgressAnswer(int ExerciseId, string ExersiceStatus, float Calories);
    public record ProgressAnswer(List<ExerciseProgressAnswer> ExerciseList, int RewardSum);
    public record FinishRequest(string IdempotencyKey);
    public record TaskProgressAnswer(Guid TaskId, List<ExerciseProgressAnswer> ExerciseList, string TaskStatus, int RewardSum);
    public class Program
    {
        
        public static void Main(string[] args)
        {


            var builder = WebApplication.CreateBuilder(args);

            Env.Load("../.env");
            string secretKey    = Environment.GetEnvironmentVariable("JWT_SECRET_KEY") ?? throw new InvalidOperationException("Ключ не найден");
            string issuer       = Environment.GetEnvironmentVariable("JWT_ISSUER") ?? throw new InvalidOperationException("JWT_ISSUER не найден");
            string audience     = Environment.GetEnvironmentVariable("JWT_AUDIENCE") ?? throw new InvalidOperationException("JWT_AUDIENCE не найден");
            int jwtExpirationMinutes;
            string emailKey = Environment.GetEnvironmentVariable("EMAIL_KEY") ?? throw new InvalidOperationException("Данные для подключения к базе не найдены");
            string postgressDB = Environment.GetEnvironmentVariable("POSTGRES_DB") ?? throw new InvalidOperationException("Имя базы не найдено");
            string postgressUser = Environment.GetEnvironmentVariable("POSTGRES_USER") ?? throw new InvalidOperationException("Имя пользователя базы не найдено");
            string postgressPassword = Environment.GetEnvironmentVariable("POSTGRES_PASSWORD") ?? throw new InvalidOperationException("Пароль базы не найдено");
            string postgressHost = Environment.GetEnvironmentVariable("POSTGRES_HOST") ?? throw new InvalidOperationException("Хост базы не найден");
            string exstraParams = Environment.GetEnvironmentVariable("EXTRA_PARAMS") ?? "";

            string databaseConnectParams = $"Host={postgressHost};Database={postgressDB};Username={postgressUser};Password={postgressPassword};{exstraParams}";
            bool parseResult = int.TryParse(Environment.GetEnvironmentVariable("JWT_EXPIRATION_MINUTES") ?? throw new InvalidOperationException("JWT_EXPIRATION_MINUTES не найден"), out jwtExpirationMinutes);
            if (!parseResult)
                throw new InvalidOperationException($"JWT_EXPIRATION_MINUTES имеет некорректное значение. Ожидается целое число.");


            builder.Services.AddDbContext<sportappContext>(options =>
                options.UseNpgsql(databaseConnectParams));
            builder.Services
                .AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
                .AddJwtBearer(options =>
                {
                    options.TokenValidationParameters = new TokenValidationParameters
                    {
                        ValidateIssuer = true,
                        ValidIssuer = issuer,
                        ValidateAudience = true,
                        ValidAudience = audience,
                        ValidateLifetime = true,
                        ValidateIssuerSigningKey = true,
                        IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(secretKey))
                    };
                });

            builder.Services.AddAuthorization();
            builder.Services.AddMemoryCache();
            builder.Services.AddOpenApi();
            builder.Services.AddHealthChecks().AddNpgSql(databaseConnectParams);

            var app = builder.Build();

            if (app.Environment.IsDevelopment())
            {
                app.MapOpenApi();
            }

            app.UseHttpsRedirection();

            app.UseAuthentication();
            app.UseAuthorization();

            app.MapHealthChecks("/health");
            app.MapPost("/api/auth/register", async ([FromBody] LoginRecord request, HttpContext httpContext, sportappContext db, IMemoryCache cache) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult passwordCheck = Tools.CheckPassword(request.Password);
                CheckResult phoneCheck = Tools.CheckPhone(request.Phone);

                if (loginCheck.error)
                {
                    errors["login"] = new[] { loginCheck.errorMessage };
                }
                if(emailCheck.error)
                {
                    errors["email"] = new[] { emailCheck.errorMessage };
                }
                if (passwordCheck.error)
                {
                    errors["password"] = new[] { passwordCheck.errorMessage };
                }
                if (phoneCheck.error)
                {
                    errors["phone"] = new[] { phoneCheck.errorMessage };
                }
                if(string.IsNullOrEmpty(request.EmailCode))
                {
                    errors["email"] = new[] { "Для подтверждения почты необходим код" };
                }
                string cacheKey = $"email_confirm_{request.Email}";
                string? codeHash = cache.Get<string>(cacheKey);
                if (string.IsNullOrEmpty(codeHash))
                {
                    errors["email"] = new[] { "Запроса на подтверждение этой почты не обнаружено" };
                }
                else if (!string.IsNullOrEmpty(request.EmailCode) && !BCrypt.Net.BCrypt.Verify(request.EmailCode, codeHash))
                {
                    errors["email"] = new[] { "Код неверный" };
                }
                var users = await db.Users.ToListAsync();
                int findLogin = (from user in users where user.Login == request.Login select user).Count();
                if (findLogin != 0)
                {
                    errors["login"] = new[] { "Регистрация невозможна, текущий логин занят" };
                }
                if(!string.IsNullOrEmpty(request.Phone))
                {
                    int findPhone = (from user in users where user.PhoneNumber == request.Phone select user).Count();
                    if (findPhone != 0)
                    {
                        errors["phone"] = new[] { "Регистрация невозможна, текущий номер занят" };
                    }
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                cache.Remove(cacheKey);
                User newUser = new User();
                newUser.Id = Guid.NewGuid();
                newUser.Login = request.Login;
                newUser.Balance = 0;
                newUser.XpPoints = 0;
                newUser.DaysStraight = 0;
                newUser.Email = request.Email;
                if (!string.IsNullOrEmpty(request.Phone))
                    newUser.PhoneNumber = request.Phone;
                newUser.PasswordHash = BCrypt.Net.BCrypt.HashPassword(request.Password, workFactor: 12);
                newUser.CreatedAt = DateTime.UtcNow;
                db.Users.Add(newUser);
                
                string refreshToken = Tools.GenerateToken(32);
                RefreshToken newRefreshToken = new RefreshToken
                {
                    Id = Guid.NewGuid(),
                    UserId = newUser.Id,
                    TokenHash = Tools.HashString(refreshToken),
                    ExpiresAt = DateTime.UtcNow.AddDays(30),
                    Device = httpContext.Request.Headers.UserAgent.ToString() ?? "unknown",
                    CreatedAt = DateTime.UtcNow,
                    Ip = httpContext.Connection.RemoteIpAddress,
                };
                db.RefreshTokens.Add(newRefreshToken);
                await db.SaveChangesAsync();

                LoginAnswer loginAnswer = new LoginAnswer(refreshToken);
                return Results.Ok(loginAnswer);
            });
            app.MapPost("/api/auth/login", async ([FromBody] LoginRecord request, HttpContext httpContext, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult passwordCheck = Tools.CheckPassword(request.Password);
                CheckResult phoneCheck = Tools.CheckPhone(request.Phone);

                var users = await db.Users.ToListAsync();
                User? currentUser = null;
                if (!loginCheck.error && !passwordCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Login == request.Login);
                }
                else if (!emailCheck.error && !passwordCheck.error)
                { 
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Email == request.Email);
                }
                else if (!string.IsNullOrEmpty(request.Phone) && !phoneCheck.error && !passwordCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.PhoneNumber == request.Phone);
                }
                else
                {
                    errors["authorisation"] = new[] { "Не данные введены не корректно" };
                }

                bool errFlag = false;
                if (currentUser == null)
                    errFlag = true;
                else
                {
                    if (!BCrypt.Net.BCrypt.Verify(request.Password, currentUser.PasswordHash))
                        errFlag = true;
                }

                if (errFlag)
                    errors["authorisation"] = new[] { "Пользователя с такими данными не существует" };
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                if (currentUser != null)
                {
                    string refreshToken = Tools.GenerateToken(32);
                    RefreshToken newRefreshToken = new RefreshToken
                    {
                        Id = Guid.NewGuid(),
                        UserId = currentUser.Id,
                        TokenHash = Tools.HashString(refreshToken),
                        ExpiresAt = DateTime.UtcNow.AddDays(30),
                        Device = httpContext.Request.Headers.UserAgent.ToString() ?? "unknown",
                        CreatedAt = DateTime.UtcNow,
                        Ip = httpContext.Connection.RemoteIpAddress,
                        User = currentUser
                    };
                    db.RefreshTokens.Add(newRefreshToken);
                    await db.SaveChangesAsync();

                    LoginAnswer loginAnswer = new LoginAnswer(refreshToken);
                    return Results.Ok(loginAnswer);
                }
                return Results.InternalServerError();
            });
            app.MapGet("/api/users/me", async (ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var errors = new Dictionary<string, string[]>();
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser != null)
                {
                    var metrics = await db.UserBodyMetrics
                                        .Where(m => m.UserId == currentUser.Id)
                                        .OrderByDescending(m => m.RecordedAt)
                                        .ToListAsync();
                    return Results.Ok(new
                    {
                        login = currentUser.Login,
                        nickname = currentUser.Nickname,
                        phone = currentUser.PhoneNumber,
                        email = currentUser.Email,
                        createdAt = currentUser.CreatedAt,
                        balance = currentUser.Balance,
                        daysStraight = currentUser.DaysStraight,
                        xpPoints = currentUser.XpPoints,
                        weight = metrics.Count > 0 ? metrics[0].Weight : null,
                        height = metrics.Count > 0 ? metrics[0].Height : null
                    });
                }
                else
                {
                    return Results.InternalServerError();
                }
            }).RequireAuthorization();
            app.MapPost("/api/auth/email-confirm", async ([FromBody] EmailConfirmRequest request, sportappContext db, IMemoryCache cache) =>
            {
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                User? currentUser = null;
                var errors = new Dictionary<string, string[]>();
                if (emailCheck.error)
                {
                    errors["email"] = new[] { emailCheck.errorMessage };
                }
                else if (loginCheck.error)
                {
                    errors["login"] = new[] { loginCheck.errorMessage };
                }
                else
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Email == request.Email);
                }
                if (currentUser != null)
                    errors["email"] = new[] { "Почта уже подтверждена" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                string cacheKey = $"email_confirm_{request.Email}";
                string code = Tools.GenerateCode();
                string codeHash = BCrypt.Net.BCrypt.HashPassword(code, workFactor: 12);
                EmailData emailData = new EmailData("Подтверждение электронного адреса", EmailGenerator.GenerateCodeHTML(request.Login, code));
                if (EmailSender.SendEmail(request.Login, request.Email, emailData, emailKey).Result)
                    cache.Set(cacheKey, codeHash, new MemoryCacheEntryOptions
                    {
                        AbsoluteExpirationRelativeToNow = TimeSpan.FromMinutes(15)
                    });
                else
                    return Results.InternalServerError();

                return Results.Ok();
            });
            app.MapPost("/api/auth/forgot-password/request", async ([FromBody] ForgotPasswordRequest request, sportappContext db, IMemoryCache cache) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult phoneCheck = Tools.CheckPhone(request.Phone);

                var users = await db.Users.ToListAsync();
                User? currentUser = null;
                if (!loginCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Login == request.Login);
                }
                else if (!emailCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Email == request.Email);
                }
                else if (!string.IsNullOrEmpty(request.Phone) && !phoneCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.PhoneNumber == request.Phone);
                }

                if (currentUser == null || string.IsNullOrEmpty(currentUser.PasswordHash))
                {
                    errors["authentification"] = new[] { "Данные введены не корректно" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (currentUser == null)
                    return Results.InternalServerError();

                string token = Tools.GenerateToken(32);
                string cacheKey = $"code_token_{token}_{currentUser.Login}";
                string code = Tools.GenerateCode();
                string codeHash = BCrypt.Net.BCrypt.HashPassword(code, workFactor: 12);
                EmailData emailData = new EmailData("Подтверждение ", EmailGenerator.GenerateCodeHTML(currentUser.Login, code));
                if (EmailSender.SendEmail(currentUser.Login, currentUser.Email, emailData, emailKey).Result)
                    cache.Set(cacheKey, codeHash, new MemoryCacheEntryOptions
                    {
                        AbsoluteExpirationRelativeToNow = TimeSpan.FromMinutes(15)
                    });
                else
                    return Results.InternalServerError();
                CodeTokenAnswer passwordResetAnswer = new CodeTokenAnswer(token);
                return Results.Ok(passwordResetAnswer);
            });
            app.MapPost("/api/auth/forgot-password/code", async ([FromBody] ForgotPasswordCodeRequest request, sportappContext db, IMemoryCache cache) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult phoneCheck = Tools.CheckPhone(request.Phone);

                var users = await db.Users.ToListAsync();
                User? currentUser = null;
                if (!loginCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Login == request.Login);
                }
                else if (!emailCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Email == request.Email);
                }
                else if (!string.IsNullOrEmpty(request.Phone) && !phoneCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.PhoneNumber == request.Phone);
                }

                if (currentUser == null)
                {
                    errors["authentification"] = new[] { "Данные введены не корректно" };
                }

                if (string.IsNullOrEmpty(request.CodeToken))
                {
                    errors["CodeToken"] = new[] { "Для отправки кода необходим токен" };
                }

                if (string.IsNullOrEmpty(request.EmailCode))
                {
                    errors["EmailCode"] = new[] { "Необходим код подтверждения" };
                }
                if (currentUser != null)
                {
                    string cacheKey = $"code_token_{request.CodeToken}_{currentUser.Login}";
                    string? codeHash = cache.Get<string>(cacheKey);
                    if (string.IsNullOrEmpty(codeHash))
                    {
                        errors["password"] = new[] { "Запроса на смену пароля не обнаружено" };
                    }
                    else if (!string.IsNullOrEmpty(request.EmailCode) && !BCrypt.Net.BCrypt.Verify(request.EmailCode, codeHash))
                    {
                        errors["EmailCode"] = new[] { "Код неверный" };
                    }
                }
                else
                {
                    errors["user"] = new[] { "Ошибка" };
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (currentUser == null)
                    return Results.InternalServerError();

                string resetToken = Tools.GenerateToken(32);
                string tokenHash = BCrypt.Net.BCrypt.HashPassword(resetToken, workFactor: 12);
                string resetTokenCacheKey = $"password_reset_{currentUser.Login}";
                cache.Remove($"code_token_{request.CodeToken}_{currentUser.Login}");
                cache.Set(resetTokenCacheKey, tokenHash, new MemoryCacheEntryOptions
                {
                    AbsoluteExpirationRelativeToNow = TimeSpan.FromMinutes(15)
                });
                Console.WriteLine($"resetTokenCacheKey: {resetTokenCacheKey}");
                ResetPasswordTokenAnswer answer = new ResetPasswordTokenAnswer(resetToken);
                return Results.Ok(answer);
            });
            app.MapPost("/api/auth/forgot-password/reset", async ([FromBody] ForgotPasswordResetRequest request, sportappContext db, IMemoryCache cache) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult loginCheck = Tools.CheckLogin(request.Login);
                CheckResult emailCheck = Tools.CheckEmail(request.Email);
                CheckResult phoneCheck = Tools.CheckPhone(request.Phone);
                CheckResult passwordCheck = Tools.CheckPassword(request.NewPassword);

                var users = await db.Users.ToListAsync();
                User? currentUser = null;
                if (!loginCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Login == request.Login);
                }
                else if (!emailCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.Email == request.Email);
                }
                else if (!string.IsNullOrEmpty(request.Phone) && !phoneCheck.error)
                {
                    currentUser = await db.Users.FirstOrDefaultAsync(user => user.PhoneNumber == request.Phone);
                }

                if(passwordCheck.error)
                {
                    errors["password"] = new[] { passwordCheck.errorMessage };
                }

                if (currentUser == null || string.IsNullOrEmpty(currentUser.PasswordHash))
                {
                    errors["authentification"] = new[] { "Данные введены не корректно" };
                }

                if (currentUser != null)
                {
                    string cacheKey = $"password_reset_{currentUser.Login}";
                    Console.WriteLine($"resetTokenCacheKey: {cacheKey}");
                    string? tokenHash = cache.Get<string>(cacheKey);
                    Console.WriteLine($"tokenHash: {tokenHash}");
                    if (string.IsNullOrEmpty(tokenHash))
                    {
                        errors["password"] = new[] { "Запроса на смену пароля не обнаружено" };
                    }
                    else if (!string.IsNullOrEmpty(request.ResetPasswordToken) && !BCrypt.Net.BCrypt.Verify(request.ResetPasswordToken, tokenHash))
                    {
                        errors["EmailCode"] = new[] { "Код неверный" };
                    }
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (currentUser == null)
                    return Results.InternalServerError();

                currentUser.PasswordHash = BCrypt.Net.BCrypt.HashPassword(request.NewPassword, workFactor: 12);
                cache.Remove($"password_reset_{currentUser.Login}");
                await db.SaveChangesAsync();
                return Results.Ok();
            });
            app.MapPost("/api/auth/refresh", async([FromBody] RefreshTokenRequest request, HttpContext httpContext, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();

                if(string.IsNullOrEmpty(request.RefreshToken))
                {
                    errors["RefreshToken"] = new[] { "RefreshToken не может быть пустым" };
                }

                string hashedToken = Tools.HashString(request.RefreshToken);
                User? user = null;
                string device = httpContext.Request.Headers.UserAgent.ToString() ?? "unknown";
                RefreshToken? oldRefreshToken = await db.RefreshTokens.Include(rt => rt.User).FirstOrDefaultAsync(rt => rt.TokenHash == hashedToken && rt.Device == device);
                if (oldRefreshToken == null)
                {
                    return Results.Unauthorized();
                }
                else if (oldRefreshToken.ExpiresAt < DateTime.UtcNow)
                {
                    return Results.Unauthorized();
                }
                else if (oldRefreshToken.RevokedAt != null)
                {
                    return Results.Unauthorized();
                }
                if (oldRefreshToken != null)
                {
                    user = oldRefreshToken.User;
                }
                if (user == null)
                {
                    return Results.Unauthorized();
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (oldRefreshToken == null)
                    return Results.InternalServerError();

                string jwt = GenerateJwtToken(user, secretKey, issuer, audience, jwtExpirationMinutes);
                string newRefreshToken = Tools.GenerateToken(32);
                RefreshToken NewRefreshToken = new RefreshToken
                {
                    Id = Guid.NewGuid(),
                    UserId = user.Id,
                    TokenHash = Tools.HashString(newRefreshToken),
                    ExpiresAt = DateTime.UtcNow.AddDays(30),
                    Device = httpContext.Request.Headers.UserAgent.ToString() ?? "unknown",
                    CreatedAt = DateTime.UtcNow,
                    Ip = httpContext.Connection.RemoteIpAddress,
                    User = user,
                };
                oldRefreshToken.RevokedAt = DateTime.UtcNow;
                oldRefreshToken.ReplacedBy = NewRefreshToken.Id;
                db.RefreshTokens.Add(NewRefreshToken);
                await db.SaveChangesAsync();
                return Results.Ok(new RefreshTokenAnswer(jwt, newRefreshToken));
            });
            app.MapPost("/api/auth/logout", async ([FromBody] LogoutRequest request, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var errors = new Dictionary<string, string[]>();
                var users = await db.Users.ToListAsync();
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                string hashedToken = Tools.HashString(request.RefreshToken);
                RefreshToken? RefreshToken = await db.RefreshTokens.Include(rt => rt.User).FirstOrDefaultAsync(rt => rt.TokenHash == hashedToken);
                if (RefreshToken != null && currentUser != null && RefreshToken.RevokedAt == null && RefreshToken.UserId == currentUser.Id)
                {
                    RefreshToken.RevokedAt = DateTime.UtcNow;
                }
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPut("/api/users/me", async ([FromBody] UserInfoChangeRequest request, ClaimsPrincipal user, sportappContext db, IMemoryCache cache) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var errors = new Dictionary<string, string[]>();
                var users = await db.Users.ToListAsync();
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                {
                    return Results.InternalServerError();
                }
                if (!string.IsNullOrEmpty(request.NewLogin))
                {
                    CheckResult loginCheck = Tools.CheckLogin(request.NewLogin);
                    if (loginCheck.error)
                    {
                        errors["NewLogin"] = new[] { loginCheck.errorMessage };
                    }
                    else
                    {
                        int findLogin = (from findUser in users where findUser.Login == request.NewLogin select findUser).Count();
                        if (findLogin > 0)
                        {
                            errors["NewLogin"] = new[] { "Текущий логин уже занят" };
                        }
                    }
                }
                if (!string.IsNullOrEmpty(request.NewNickname))
                {
                    CheckResult nicknameCheck = Tools.CheckNickname(request.NewNickname);
                    if (nicknameCheck.error)
                    {
                        errors["NewNickname"] = new[] { nicknameCheck.errorMessage };
                    }
                }
                if (!string.IsNullOrEmpty(request.NewEmail))
                {
                    CheckResult emailCheck = Tools.CheckEmail(request.NewEmail);
                    if (emailCheck.error)
                    {
                        errors["NewEmail"] = new[] { emailCheck.errorMessage };
                    }
                    else
                    {
                        int findEmail = (from findUser in users where findUser.Email == request.NewEmail select findUser).Count();
                        if (findEmail > 0)
                        {
                            errors["NewEmail"] = new[] { "Текущая почта уже занята" };
                        }
                        else
                        {
                            string cacheKey = $"email_change_confirm_{request.NewEmail}";
                            string? codeHash = cache.Get<string>(cacheKey);
                            if (string.IsNullOrEmpty(codeHash))
                            {
                                errors["email"] = new[] { "Запроса на подтверждение этой почты не обнаружено" };
                            }
                            else if (string.IsNullOrEmpty(request.EmailCode) || !BCrypt.Net.BCrypt.Verify(request.EmailCode, codeHash))
                            {
                                errors["email"] = new[] { "Код неверный" };
                            }
                        }
                    }
                }
                if (!string.IsNullOrEmpty(request.NewPhone))
                {
                    CheckResult phoneCheck = Tools.CheckPhone(request.NewPhone);
                    if (phoneCheck.error)
                    {
                        errors["NewPhone"] = new[] { phoneCheck.errorMessage };
                    }
                    else
                    {
                        int findPhone = (from findUser in users where findUser.PhoneNumber == request.NewPhone select findUser).Count();
                        if (findPhone > 0)
                        {
                            errors["NewPhone"] = new[] { "Текущий номер уже занят" };
                        }
                    }
                }
                if (!string.IsNullOrEmpty(request.NewPassword))
                {
                    CheckResult passwordCheck = Tools.CheckPassword(request.NewPassword);
                    if (passwordCheck.error)
                    {
                        errors["NewPassword"] = new[] { passwordCheck.errorMessage };
                    }
                }
                if (request.Weight.HasValue)
                {
                    if (request.Weight.Value < 0 || request.Weight.Value > 700)
                    {
                        errors["Weight"] = new[] { "Вес находится в недопустимом диапазоне" };
                    }
                }
                if (request.Height.HasValue)
                {
                    if (request.Height.Value < 0 || request.Height.Value > 300)
                    {
                        errors["Height"] = new[] { "Рост находится в недопустимом диапазоне" };
                    }
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (!string.IsNullOrEmpty(request.NewLogin))
                {
                    currentUser.Login = request.NewLogin;
                }
                if (!string.IsNullOrEmpty(request.NewNickname))
                {
                    currentUser.Nickname = request.NewNickname;
                }
                if (!string.IsNullOrEmpty(request.NewEmail))
                {
                    currentUser.Email = request.NewEmail;
                    string cacheKey = $"email_change_confirm_{request.NewEmail}";
                    cache.Remove(cacheKey);
                }
                if (!string.IsNullOrEmpty(request.NewPhone))
                {
                    currentUser.PhoneNumber = request.NewPhone;
                }
                if (!string.IsNullOrEmpty(request.NewPassword))
                {
                    currentUser.PasswordHash = BCrypt.Net.BCrypt.HashPassword(request.NewPassword, workFactor: 12);
                }
                
                if (request.Weight.HasValue || request.Height.HasValue)
                {
                    List<UserBodyMetric> metrics = new List<UserBodyMetric>();
                    metrics = await db.UserBodyMetrics
                                        .Where(m => m.UserId == currentUser.Id)
                                        .OrderByDescending(m => m.RecordedAt)
                                        .ToListAsync();
                    UserBodyMetric newMetrics = new();
                    newMetrics.UserId = currentUser.Id;
                    if (metrics.Count > 0)
                    {
                        newMetrics.Height = metrics[0].Height;
                        newMetrics.Weight = metrics[0].Weight;
                    }
                    newMetrics.Height = request.Height.HasValue ? request.Height.Value : newMetrics.Height;
                    newMetrics.Weight = request.Weight.HasValue ? request.Weight.Value : newMetrics.Weight;
                    newMetrics.Source = "PROFILE";
                    newMetrics.RecordedAt = DateTime.UtcNow;

                    db.UserBodyMetrics.Add(newMetrics);
                }

                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPost("/api/users/me/email-confirm", async ([FromBody] EmailChangeRequest request, ClaimsPrincipal user, sportappContext db, IMemoryCache cache) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var errors = new Dictionary<string, string[]>();
                var users = await db.Users.ToListAsync();
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                CheckResult emailCheck = Tools.CheckEmail(request.NewEmail);
                if (emailCheck.error)
                {
                    errors["email"] = new[] { emailCheck.errorMessage };
                }
                int findEmail = (from findUser in users where findUser.Email == request.NewEmail select findUser).Count();
                if (findEmail > 0)
                {
                    errors["NewEmail"] = new[] { "Текущая почта уже занята" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (currentUser == null)
                    return Results.InternalServerError();    
                string cacheKey = $"email_change_confirm_{request.NewEmail}";
                string code = Tools.GenerateCode();
                string codeHash = BCrypt.Net.BCrypt.HashPassword(code, workFactor: 12);
                EmailData emailData = new EmailData("Подтверждение смены электронного адреса", EmailGenerator.GenerateCodeHTML(currentUser.Login, code));
                if (EmailSender.SendEmail(currentUser.Login, request.NewEmail, emailData, emailKey).Result)
                    cache.Set(cacheKey, codeHash, new MemoryCacheEntryOptions
                    {
                        AbsoluteExpirationRelativeToNow = TimeSpan.FromMinutes(15)
                    });
                else
                    return Results.InternalServerError();

                return Results.Ok();
            }).RequireAuthorization();
            app.MapGet("/api/partners", async (sportappContext db) =>
            {
                List<Partner> partners = await db.Partners.ToListAsync();
                return Results.Ok(partners);
            }).RequireAuthorization();
            app.MapGet("/api/partners/{id:int}", async (int id, sportappContext db) =>
            {
                Partner? partner = await db.Partners.FirstOrDefaultAsync(p => p.Id == id);
                if (partner == null)
                    return Results.NotFound();
                return Results.Ok(partner);
            }).RequireAuthorization();
            app.MapPost("/api/partners", async (PartnerRequest request, sportappContext db) =>
            {
                CheckResult emailCheck = Tools.CheckEmail(request.ContactEmail);
                CheckResult phoneCheck = Tools.CheckPhone(request.ContactPhone);
                var errors = new Dictionary<string, string[]>();
                if (emailCheck.error == true)
                {
                    errors["EmailCheck"] = new[] { emailCheck.errorMessage };
                }
                if (phoneCheck.error == true)
                {
                    errors["PhoneCheck"] = new[] { phoneCheck.errorMessage };
                }
                if (string.IsNullOrEmpty(request.Name))
                {
                    errors["Name"] = new[] { "Имя партнёра обязательно" };
                }
                if (string.IsNullOrEmpty(request.Logo))
                {
                    errors["Logo"] = new[] { "Логитип партнёра обязателен" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Partner partner = new Partner();
                partner.Name = request.Name;
                partner.Logo = request.Logo;
                partner.ContactName = request.ContactName;
                partner.ContactEmail = request.ContactEmail;
                partner.ContactPhone = request.ContactPhone;
                db.Partners.Add(partner);
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/partners/{id:int}", async (int id, PartnerRequest request, sportappContext db) =>
            {
                
                CheckResult emailCheck = Tools.CheckEmail(request.ContactEmail);
                CheckResult phoneCheck = Tools.CheckPhone(request.ContactPhone);
                var errors = new Dictionary<string, string[]>();
                if (emailCheck.error == true)
                {
                    errors["EmailCheck"] = new[] { emailCheck.errorMessage };
                }
                if (phoneCheck.error == true)
                {
                    errors["PhoneCheck"] = new[] { phoneCheck.errorMessage };
                }
                if (string.IsNullOrEmpty(request.Name))
                {
                    errors["Name"] = new[] { "Имя партнёра обязательно" };
                }
                if (string.IsNullOrEmpty(request.Logo))
                {
                    errors["Logo"] = new[] { "Логитип партнёра обязателен" };
                }
                Partner? currentPartner = await db.Partners.FirstOrDefaultAsync(p => p.Id == id);
                if (currentPartner == null)
                    return Results.NotFound();

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                currentPartner.Name = request.Name;
                currentPartner.Logo = request.Logo;
                currentPartner.ContactName = request.ContactName;
                currentPartner.ContactEmail = request.ContactEmail;
                currentPartner.ContactPhone = request.ContactPhone;
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/partners/{id:int}", async (int id, sportappContext db) =>
            {
                var partner = await db.Partners.FirstOrDefaultAsync(p => p.Id == id);
                if (partner == null)
                    return Results.NotFound();

                db.Partners.Remove(partner);
                await db.SaveChangesAsync();

                return Results.NoContent();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPost("/api/tags", async ([FromBody] TagsRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                if (string.IsNullOrEmpty(request.Code) && request.Code.Length > 50)
                {
                    errors["Code"] = new[] { "Код некорректный" };
                }
                if(string.IsNullOrEmpty(request.Name) && request.Name.Length > 100)
                {
                    errors["Name"] = new[] { "Имя некорректно" };
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Tag newTag = new Tag();
                newTag.Code = request.Code;
                newTag.Name = request.Name;
                db.Tags.Add(newTag);
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/tags/{id:int}", async (int id, [FromBody] TagsRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                Tag? tag = db.Tags.FirstOrDefault(t => t.Id == id);
                if (tag == null)
                {
                    errors["Tag"] = new[] { "Тег не обнаружен" };
                }
                if (string.IsNullOrEmpty(request.Code) && request.Code.Length > 50)
                {
                    errors["Code"] = new[] { "Код некорректный" };
                }
                if (string.IsNullOrEmpty(request.Name) && request.Name.Length > 100)
                {
                    errors["Name"] = new[] { "Имя некорректно" };
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                if (tag != null)
                {
                    tag.Code = request.Code;
                    tag.Name = request.Name;
                    await db.SaveChangesAsync();
                }
                else
                {
                    return Results.InternalServerError();
                }
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/tags/{id:int}", async (int id, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                Tag? tag = db.Tags.FirstOrDefault(t => t.Id == id);
                if (tag == null)
                {
                    errors["Tag"] = new[] { "Тег не обнаружен" };
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                if (tag != null)
                {
                    db.Tags.Remove(tag);
                    await db.SaveChangesAsync();
                }
                else
                {
                    return Results.InternalServerError();
                }
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/tags", async (sportappContext db) =>
            {
                var tags = await db.Tags
                    .Select(t => new
                    {
                        t.Id,
                        t.Name
                    })
                    .ToListAsync();

                return Results.Ok(tags);
            }).RequireAuthorization();
            app.MapGet("/api/tags/{id:int}", async (int id, sportappContext db) =>
            {
                var tag = await db.Tags
                    .Where(t => t.Id == id)
                    .Select(t => new
                    {
                        t.Id,
                        t.Name
                    })
                    .FirstOrDefaultAsync();

                return tag != null ? Results.Ok(tag) : Results.NotFound();
            }).RequireAuthorization();
            app.MapPost("/api/users/me/survey", async ([FromBody] SurveyRequest request, ClaimsPrincipal user, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var users = await db.Users.ToListAsync();
                var tags = db.Tags;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();

                var userSurveys = await db.UserSurveys.Where(s => s.UserId == currentUser.Id).ToListAsync();
                if (userSurveys.Count > 0)
                    errors["Surveys"] = new[] { "Анкета уже была создана" };

                if (!request.Weight.HasValue)
                    errors["Weight"] = new[] { "Вес обязателен" };
                else if (request.Weight.Value < 0 || request.Weight.Value > 700)
                    errors["Weight"] = new[] { "Вес в недопустимом диапазоне" };

                if (!request.Height.HasValue)
                    errors["Height"] = new[] { "Рост обязателен" };
                else if (request.Height.Value < 0 || request.Height.Value > 300)
                    errors["Height"] = new[] { "Рост в недопустимом диапазоне" };

                if (request.RecommendedTagsId != null || request.ExcludedTagsId != null)
                {
                    if (request.RecommendedTagsId != null)
                    {
                        foreach (var tagId in request.RecommendedTagsId)
                        {
                            if (!await tags.AnyAsync(t => t.Id == tagId))
                                errors["RecommendedTagsId"] = new[] { $"Тега с номером {tagId} не существует" };
                        }
                    }
                    if (request.ExcludedTagsId != null)
                    {
                        foreach (var tagId in request.ExcludedTagsId)
                        {
                            if (!await tags.AnyAsync(t => t.Id == tagId))
                                errors["ExcludedTagsId"] = new[] { $"Тега с номером {tagId} не существует" };
                        }
                    }
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (request.Height.HasValue && request.Weight.HasValue)
                {
                    UserBodyMetric metric = new UserBodyMetric();
                    metric.UserId = currentUser.Id;
                    metric.Height = request.Height;
                    metric.Weight = request.Weight;
                    metric.Source = "SURVEY";
                    metric.RecordedAt = DateTime.UtcNow;
                    await db.UserBodyMetrics.AddAsync(metric);
                }

                UserSurvey userSurvey = new UserSurvey();

                userSurvey.UserId = currentUser.Id;
                userSurvey.Goal = string.IsNullOrEmpty(request.Goal) ? null : request.Goal;
                userSurvey.ActivityLevel = "NOVICE";
                userSurvey.CreatedAt = DateTime.UtcNow;

                await db.UserSurveys.AddAsync(userSurvey);
                if (request.RecommendedTagsId != null)
                {
                    foreach (var id in request.RecommendedTagsId.Distinct())
                    {
                        var tag = await tags.FindAsync(id);
                        if (tag != null)
                        {
                            userSurvey.TagsNavigation.Add(tag);
                        }
                    }
                }
                if (request.ExcludedTagsId != null)
                {
                    foreach (var id in request.ExcludedTagsId.Distinct())
                    {
                        var tag = await tags.FindAsync(id);
                        if (tag != null)
                        {
                            userSurvey.Tags.Add(tag);
                        }
                    }
                }

                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapGet("/api/users/me/goal", async (ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null) return Results.InternalServerError();

                var survey = await db.UserSurveys.FirstOrDefaultAsync(s => s.UserId == currentUser.Id);
                if (survey == null)
                    return Results.NotFound();
                return Results.Ok(new { goal = survey.Goal });
            }).RequireAuthorization();
            app.MapPut("/api/users/me/goal", async ([FromBody] GoalRequst request, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null) return Results.InternalServerError();

                var survey = await db.UserSurveys.FirstOrDefaultAsync(s => s.UserId == currentUser.Id);
                if (survey == null)
                    return Results.NotFound();
                survey.Goal = request.Goal;
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapGet("/api/users/me/recomended-tags", async (ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var users = await db.Users.ToListAsync();
                var tags = db.Tags;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);

                if (currentUser == null)
                    return Results.InternalServerError();

                var survey = await db.UserSurveys.Include(s => s.TagsNavigation).FirstOrDefaultAsync(s => s.UserId == currentUser.Id);
                if (survey == null)
                    return Results.NotFound();

                List<Tag> recomendedTags_ = survey.TagsNavigation.ToList();

                return Results.Ok(new { TagsId = recomendedTags_.Select(t => t.Id ) } );
            }).RequireAuthorization();
            app.MapPut("/api/users/me/recomended-tags", async ([FromBody] TagsRequst request, ClaimsPrincipal user, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var users = await db.Users.ToListAsync();
                var tags = db.Tags;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);

                if (currentUser == null)
                    return Results.InternalServerError();

                if (request.TagsId != null)
                {
                    foreach (var tagId in request.TagsId)
                    {
                        if (!await tags.AnyAsync(t => t.Id == tagId))
                            errors["TagsId"] = new[] { $"Тега с номером {tagId} не существует" };
                    }
                }
                var survey = await db.UserSurveys.Include(s => s.TagsNavigation).FirstOrDefaultAsync(s => s.UserId == currentUser.Id);
                if (survey == null)
                    errors["Survey"] = new[] { "Анкета не найдена" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                
                if (request.TagsId != null && survey != null)
                {
                    survey.TagsNavigation.Clear();
                    foreach (var id in request.TagsId.Distinct())
                    {
                        var tag = await tags.FindAsync(id);
                        if (tag != null)
                        {
                            survey.TagsNavigation.Add(tag);
                        }
                    }
                }
                else
                    return Results.NotFound();
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPut("/api/users/me/excluded-tags", async ([FromBody] TagsRequst request, ClaimsPrincipal user, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                var users = await db.Users.ToListAsync();
                var tags = db.Tags;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);

                if (currentUser == null)
                    return Results.InternalServerError();

                if (request.TagsId != null)
                {
                    foreach (var tagId in request.TagsId)
                    {
                        if (!await tags.AnyAsync(t => t.Id == tagId))
                            errors["TagsId"] = new[] { $"Тега с номером {tagId} не существует" };
                    }
                }
                var survey = await db.UserSurveys.Include(s => s.Tags).FirstOrDefaultAsync(s => s.UserId == currentUser.Id);
                if (survey == null)
                    errors["Survey"] = new[] { "Анкета не найдена" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (request.TagsId != null && survey != null)
                {
                    survey.Tags.Clear();
                    foreach (var id in request.TagsId.Distinct())
                    {
                        var tag = await tags.FindAsync(id);
                        if (tag != null)
                        {
                            survey.Tags.Add(tag);
                        }
                    }
                }
                else
                    return Results.NotFound();
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPost("/api/exercises", async ([FromBody] ExerciseRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult urlCheck = Tools.CheckHttpUrl(request.Animation);

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя упражнения обязательно" };
                else if (request.Name.Length > 255)
                    errors["Name"] = new[] { "Имя упражнения должно быть меньше 255 символов" };
                if (urlCheck.error)
                    errors["Animation"] = new[] { urlCheck.errorMessage };
                else if (request.Animation.Length > 255)
                    errors["Animation"] = new[] { "Ссылка на анимацию должна быть меньше 255 символов" };
                if (request.DefaultCalories <= 0)
                    errors["DefaultCalories"] = new[] { "Калории должны быть больше 0" };
                if (request.Reward <= 0)
                    errors["Reward"] = new[] { "Награда должна быть не менее 0" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Exercise newExercise = new Exercise();
                newExercise.Name = request.Name;
                newExercise.Description = request.Description;
                newExercise.Animation = request.Animation;
                newExercise.DefaultCalories = request.DefaultCalories;
                newExercise.Reward = request.Reward;

                await db.Exercises.AddAsync(newExercise);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/exercises", async (sportappContext db) =>
            {
                return await db.Exercises.Select(e => new { e.Id, e.Name, e.Description, e.Animation, e.DefaultCalories, e.Reward }).ToListAsync();
            }).RequireAuthorization();
            app.MapGet("/api/exercises/{id:int}", async (int id, sportappContext db) =>
            {
                var exercise = db.Exercises.Where(e => e.Id == id).Select(e => new { e.Id, e.Name, e.Description, e.Animation, e.DefaultCalories, e.Reward }).FirstOrDefault();
                return exercise != null ? Results.Ok(exercise) : Results.NotFound();
            }).RequireAuthorization();
            app.MapPut("/api/exercises/{id:int}", async (int id, [FromBody] ExerciseRequest request, sportappContext db) =>
            {
                Exercise? exercise = await db.Exercises.Where(e => e.Id == id).FirstOrDefaultAsync();
                if (exercise == null)
                    return Results.NotFound();

                var errors = new Dictionary<string, string[]>();
                CheckResult urlCheck = Tools.CheckHttpUrl(request.Animation);

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя упражнения обязательно" };
                else if (request.Name.Length > 255)
                    errors["Name"] = new[] { "Имя упражнения должно быть меньше 255 символов" };
                if (urlCheck.error)
                    errors["Animation"] = new[] { urlCheck.errorMessage };
                else if (request.Animation.Length > 255)
                    errors["Animation"] = new[] { "Ссылка на анимацию должна быть меньше 255 символов" };
                if (request.DefaultCalories <= 0)
                    errors["DefaultCalories"] = new[] { "Калории должны быть больше 0" };
                if (request.Reward <= 0)
                    errors["Reward"] = new[] { "Награда должна быть не менее 0" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                exercise.Name = request.Name;
                exercise.Description = request.Description;
                exercise.Animation = request.Animation;
                exercise.DefaultCalories = request.DefaultCalories;
                exercise.Reward = request.Reward;

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/exercises/{id:int}", async (int id, sportappContext db) =>
            {
                Exercise? exercise = await db.Exercises.Where(e => e.Id == id).FirstOrDefaultAsync();
                if (exercise == null)
                    return Results.NotFound();
                db.Exercises.Remove(exercise);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/tasks", async (sportappContext db) =>
            {
                return await db.Tasks.Select(t => new { t.Id, t.Name, t.Description, t.EstimatedDurationMinutes, t.CoverImage}).ToListAsync();
            }).RequireAuthorization();
            app.MapGet("/api/tasks/{id:Guid}", async (Guid id, sportappContext db) =>
            {
                var task = db.Tasks.Where(t => t.Id == id).Select(t => new { t.Id, t.Name, t.Description, t.EstimatedDurationMinutes, t.CoverImage }).FirstOrDefault();
                return task != null ? Results.Ok(task) : Results.NotFound();
            }).RequireAuthorization();
            app.MapPost("/api/tasks", async ([FromBody] TaskRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult urlCheck = Tools.CheckHttpUrl(request.CoverImage);

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя упражнения обязательно" };
                else if (request.Name.Length > 255)
                    errors["Name"] = new[] { "Имя упражнения должно быть меньше 255 символов" };
                if (urlCheck.error)
                    errors["CoverImage"] = new[] { urlCheck.errorMessage };
                else if (request.CoverImage.Length > 255)
                    errors["CoverImage"] = new[] { "Ссылка на анимацию должна быть меньше 255 символов" };
                if (request.EstimatedDurationMinutes <= 0)
                    errors["EstimatedDurationMinutes"] = new[] { "Примерное время должно быть больше 0" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                sport_app_server.Models.Task newTask = new sport_app_server.Models.Task();
                newTask.Name = request.Name;
                newTask.Description = request.Description;
                newTask.CoverImage = request.CoverImage;
                newTask.EstimatedDurationMinutes = request.EstimatedDurationMinutes;

                await db.Tasks.AddAsync(newTask);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/tasks/{id:Guid}", async (Guid id, [FromBody] TaskRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                CheckResult urlCheck = Tools.CheckHttpUrl(request.CoverImage);
                Models.Task? task = await db.Tasks.FirstOrDefaultAsync(t => t.Id == id);
                if (task == null)
                    return Results.NotFound();

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя упражнения обязательно" };
                else if (request.Name.Length > 255)
                    errors["Name"] = new[] { "Имя упражнения должно быть меньше 255 символов" };
                if (urlCheck.error)
                    errors["CoverImage"] = new[] { urlCheck.errorMessage };
                else if (request.CoverImage.Length > 255)
                    errors["CoverImage"] = new[] { "Ссылка на анимацию должна быть меньше 255 символов" };
                if (request.EstimatedDurationMinutes <= 0)
                    errors["EstimatedDurationMinutes"] = new[] { "Примерное время должно быть больше 0" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                task.Name = request.Name;
                task.Description = request.Description;
                task.CoverImage = request.CoverImage;
                task.EstimatedDurationMinutes = request.EstimatedDurationMinutes;

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/tasks/{id:Guid}", async (Guid id, sportappContext db) =>
            {
                Models.Task? task = await db.Tasks.Where(t => t.Id == id).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                db.Tasks.Remove(task);
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/tasks/{taskId:Guid}/exercises", async (Guid taskId, [FromBody] List<ExerciseInTaskRequest> exercisesInTask, sportappContext db) =>
            {
                Models.Task? task = await db.Tasks.Where(t => t.Id == taskId).FirstOrDefaultAsync();
                var errors = new Dictionary<string, string[]>();
                if (task == null)
                    return Results.NotFound();
                foreach (ExerciseInTaskRequest ex in exercisesInTask)
                {
                    Exercise? exercise = db.Exercises.Where(e => e.Id == ex.ExerciseId).FirstOrDefault();
                    if (exercise == null)
                        errors["ExerciseId"] = new[] { $"Упражнения с номером {ex.ExerciseId} не существует" };
                    if (ex.Repeats <= 0)
                        errors["Repeats"] = new[] { $"Значения количества повторов должны быть больше 0" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                await db.ExerciseInTasks.Where(e => e.TaskId == task.Id).ExecuteDeleteAsync();

                for (int i = 0; i < exercisesInTask.Count; i++)
                {
                    ExerciseInTask newRecord = new ExerciseInTask();
                    newRecord.TaskId = task.Id;
                    newRecord.ExerciseId = exercisesInTask[i].ExerciseId;
                    newRecord.Repeats = exercisesInTask[i].Repeats;
                    newRecord.OrderIndex = i + 1;
                    db.ExerciseInTasks.Add(newRecord);
                }
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/tasks/{taskId:Guid}/exercises", async (Guid taskId, sportappContext db) =>
            {
                return await db.ExerciseInTasks
                               .Where(eit => eit.TaskId == taskId)
                               .OrderBy(eit => eit.OrderIndex)
                               .Select(eit => new {eit.ExerciseId, eit.Repeats})
                               .ToListAsync();
            }).RequireAuthorization();
            app.MapPut("/api/tasks/{taskId:Guid}/tags", async (Guid taskId, [FromBody] TagsInTasksRequest request, sportappContext db) =>
            {
                Models.Task? task = await db.Tasks.Include(t => t.Tags).Where(t => t.Id == taskId).FirstOrDefaultAsync();
                var errors = new Dictionary<string, string[]>();
                if (task == null)
                    return Results.NotFound();

                List<int> tagsId = await db.Tags.Select(t => t.Id).ToListAsync();
                foreach (int id in request.TagIds)
                {
                    if (!tagsId.Contains(id))
                        errors["TagsId"] = new[] { $"Тега с номером {id} не существует" };
                }
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                task.Tags.Clear();
                var tags = await db.Tags.ToListAsync();
                foreach (int id in request.TagIds)
                {
                    task.Tags.Add(tags.Find(t => t.Id == id));
                }
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/tasks/{taskId:Guid}/tags", async(Guid taskId, sportappContext db) =>
            {
                var taskExists = await db.Tasks.AnyAsync(t => t.Id == taskId);
                if (!taskExists) 
                    return Results.NotFound();
                var tagIds = await db.Tasks
                                     .Where(t => t.Id == taskId)
                                     .SelectMany(t => t.Tags)
                                     .Select(tag => tag.Id)
                                     .ToListAsync();

                return Results.Ok(new TaskTagsAnswer(tagIds));
            }).RequireAuthorization();
            app.MapGet("/api/shop/categories", async (sportappContext db) => //-----------------------------------------------------------
            {
                return await db.Categories.Select(c => new CategoryAnswer(c.Id, c.Name, c.Icon)).ToListAsync();
            }).RequireAuthorization();
            app.MapGet("/api/shop/categories/{categoryId:int}", async (int categoryId, sportappContext db) =>
            {
                var category = await db.Categories.Where(c => c.Id == categoryId).Select(c => new CategoryAnswer(c.Id, c.Name, c.Icon)).FirstOrDefaultAsync();
                if (category == null)
                    return Results.NotFound();
                return Results.Ok(category);
            }).RequireAuthorization();
            app.MapPost("/api/shop/categories", async (CategoryRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя категории обязательно" };
                else if (request.Name.Length > 50)
                    errors["Name"] = new[] { "Имя должно быть не длиннее 50 символов" };

                CheckResult checkUrl = Tools.CheckHttpUrl(request.Icon);
                if (checkUrl.error)
                    errors["Icon"] = new[] { checkUrl.errorMessage };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Category newCategory = new Category();
                newCategory.Name = request.Name;
                newCategory.Icon = request.Icon;

                await db.Categories.AddAsync(newCategory);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/shop/categories/{categoryId:int}", async (int categoryId, CategoryRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();

                Category? category = db.Categories.Where(c => c.Id == categoryId).FirstOrDefault();
                if (category == null)
                    return Results.NotFound();

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя категории обязательно" };
                else if (request.Name.Length > 50)
                    errors["Name"] = new[] { "Имя должно быть не длиннее 50 символов" };

                CheckResult checkUrl = Tools.CheckHttpUrl(request.Icon);
                if (checkUrl.error)
                    errors["Icon"] = new[] { checkUrl.errorMessage };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);


                category.Name = request.Name;
                category.Icon = request.Icon;

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/shop/categories/{categoryId:int}", async (int categoryId, sportappContext db) =>
            {

                Category? category = db.Categories.Where(c => c.Id == categoryId).FirstOrDefault();
                if (category == null)
                    return Results.NotFound();

                db.Categories.Remove(category);

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/shop/items", async (sportappContext db) =>
            {
                return await db.Items.Select(i => new ItemAnswer(i.Id, i.PartnerId, i.CategoryId, i.Name, i.Price, i.IsConsumable)).ToListAsync();
            }).RequireAuthorization();
            app.MapGet("/api/shop/items/{itemId:Guid}", async (Guid itemId, sportappContext db) =>
            {
                var item = await db.Items
                    .Where(i => i.Id == itemId)
                    .Select(i => new ItemAnswer(i.Id, i.PartnerId, i.CategoryId, i.Name, i.Price, i.IsConsumable))
                    .FirstOrDefaultAsync();
                if (item == null)
                    return Results.NotFound();
                return Results.Ok(item);
            }).RequireAuthorization();
            app.MapPost("/api/shop/items", async (ItemRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                if (request.PartnerId.HasValue)
                {
                    if (!await db.Partners.AnyAsync(p => p.Id == request.PartnerId.Value))
                        errors["PartnerId"] = new[] { "Партнёра с таким Id не существует" };
                }
                else
                {
                    errors["PartnerId"] = new[] { "Id партнёра обязателен" };
                }

                if (request.CategoryId.HasValue)
                {
                    if (!await db.Categories.AnyAsync(c => c.Id == request.CategoryId.Value))
                        errors["CategoryId"] = new[] { "Категории с таким Id не существует" };
                }
                else
                {
                    errors["CategoryId"] = new[] { "Id категории обязателен" };
                }

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя обязательно" };
                else if (request.Name.Length > 50)
                    errors["Name"] = new[] { "Имя должно быть не длиннее 50 символов" };

                if (request.Price.HasValue)
                {
                    if (request.Price < 0)
                        errors["Price"] = new[] { "Цена должна быть не менее 0" };
                }
                else
                {
                    errors["Price"] = new[] { "Стоимость обязателена" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (!(request.PartnerId.HasValue && request.CategoryId.HasValue && request.Price.HasValue))
                    return Results.InternalServerError();

                Item newItem = new Item();
                newItem.PartnerId = request.PartnerId.Value;
                newItem.CategoryId = request.CategoryId.Value;
                newItem.Name = request.Name;
                newItem.Price = request.Price.Value;
                newItem.IsConsumable = request.IsConsumable == null ? true : request.IsConsumable.Value;

                await db.Items.AddAsync(newItem);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPut("/api/shop/items/{itemId:Guid}", async (Guid itemId, ItemRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                Item? item = await db.Items.Where(i => i.Id == itemId).FirstOrDefaultAsync();
                if (item == null)
                    return Results.NotFound();
                if (request.PartnerId.HasValue)
                {
                    if (!await db.Partners.AnyAsync(p => p.Id == request.PartnerId.Value))
                        errors["PartnerId"] = new[] { "Партнёра с таким Id не существует" };
                }
                else
                {
                    errors["PartnerId"] = new[] { "Id партнёра обязателен" };
                }

                if (request.CategoryId.HasValue)
                {
                    if (!await db.Categories.AnyAsync(c => c.Id == request.CategoryId.Value))
                        errors["CategoryId"] = new[] { "Категории с таким Id не существует" };
                }
                else
                {
                    errors["CategoryId"] = new[] { "Id категории обязателен" };
                }

                if (string.IsNullOrEmpty(request.Name))
                    errors["Name"] = new[] { "Имя обязательно" };
                else if (request.Name.Length > 50)
                    errors["Name"] = new[] { "Имя должно быть не длиннее 50 символов" };

                if (request.Price.HasValue)
                {
                    if (request.Price < 0)
                        errors["Price"] = new[] { "Цена должна быть не менее 0" };
                }
                else
                {
                    errors["Price"] = new[] { "Стоимость обязателена" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                if (!(request.PartnerId.HasValue && request.CategoryId.HasValue && request.Price.HasValue))
                    return Results.InternalServerError();

                item.PartnerId = request.PartnerId.Value;
                item.CategoryId = request.CategoryId.Value;
                item.Name = request.Name;
                item.Price = request.Price.Value;
                item.IsConsumable = request.IsConsumable == null ? true : request.IsConsumable.Value;

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapDelete("/api/shop/items/{itemId:Guid}", async (Guid itemId, sportappContext db) =>
            {

                var item = await db.Items
                    .Where(i => i.Id == itemId)
                    .FirstOrDefaultAsync();

                if (item == null)
                    return Results.NotFound();
                db.Items.Remove(item);
                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPost("/api/shop/promocodes", async(PromocodeRequest request, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                if (!request.ItemId.HasValue)
                    errors["ItemId"] = new[] { "Id предмета обязателен" };
                else if (!await db.Items.AnyAsync(i => i.Id == request.ItemId.Value))
                    errors["ItemId"] = new[] { "Предмет не найден" };

                if (string.IsNullOrEmpty(request.Code))
                    errors["Code"] = new[] { "Промокод обязателен" };
                else if (request.Code.Length > 255)
                    errors["Code"] = new[] { "Длина промокода не должна превышать 255 символов" };
                else if (await db.Promocodes.AnyAsync(p => p.Code == request.Code))
                    errors["Code"] = new[] { "Промокод должен быть уникальным" };

                if (!string.IsNullOrEmpty(request.Status) && !new[] { "AVAILABLE", "EXPIRED" }.Contains(request.Status))
                    errors["Status"] = new[] { "Недопустимый статус промокода" };

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);
                if (!request.ItemId.HasValue)
                    return Results.InternalServerError();

                Promocode newPromocode = new Promocode();
                newPromocode.ItemId = request.ItemId.Value;
                newPromocode.Code = request.Code;
                newPromocode.Status = string.IsNullOrEmpty(request.Status) ? "AVAILABLE" : request.Status;

                db.Promocodes.Add(newPromocode);
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/shop/promocodes", async (sportappContext db) =>
            {
                return await db.Promocodes.Select(p => new { p.Id, p.ItemId, p.Code, p.Status, p.ClaimedByUserId, p.ClaimedAt}).ToListAsync();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapGet("/api/shop/promocodes/{promocodeId:guid}", async (Guid promocodeId, sportappContext db) =>
            {
                var promocode = db.Promocodes.Where(p => p.Id == promocodeId).Select(p => new PromocodeAnswer(p.Id, p.ItemId, p.Code, p.Status, p.ClaimedByUserId, p.ClaimedAt )).FirstOrDefault();
                if (promocode == null)
                    return Results.NotFound();
                return Results.Ok(promocode);
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPost("/api/shop/promocodes/{promocodeId:guid}/revoke", async (Guid promocodeId, sportappContext db) =>
            {
                var promocode = db.Promocodes.Where(p => p.Id == promocodeId).FirstOrDefault();
                if (promocode == null)
                    return Results.NotFound();
                if (promocode.Status == "CLAIMED")
                    return Results.Conflict(new { error = "Промокод уже выдан пользователю, изменение невозможно" });
                promocode.Status = "EXPIRED";
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPost("/api/shop/promocodes/{promocodeId:guid}/restore", async (Guid promocodeId, sportappContext db) =>
            {
                var promocode = db.Promocodes.Where(p => p.Id == promocodeId).FirstOrDefault();
                if (promocode == null)
                    return Results.NotFound();
                if (promocode.Status == "CLAIMED")
                    return Results.Conflict(new { error = "Промокод уже выдан пользователю, изменение невозможно" });
                promocode.Status = "AVAILABLE";
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization(p => p.RequireRole("ADMIN"));
            app.MapPost("/api/shop/items/{itemId:Guid}/buy", async (Guid itemId, BuyRequest request, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var item = await db.Items.Where(i => i.Id == itemId).FirstOrDefaultAsync();
                if (item == null)
                    return Results.NotFound();
                if (!item.IsConsumable && await db.Promocodes.AnyAsync(p => (p.ItemId == itemId && p.ClaimedByUserId == currentUser.Id)))
                    return Results.Conflict(new { error = "Этот товар можно купить только один раз" });
                var promocode = db.Promocodes.Where(p => (p.ItemId == itemId && p.Status == "AVAILABLE")).FirstOrDefault();
                if (promocode == null)
                    return Results.Conflict(new { error = "Этот товар временно недоступен: позиции закончились" });
                var errors = new Dictionary<string, string[]>();
                if (string.IsNullOrEmpty(request.IdempotencyKey))
                    errors["IdempotencyKey"] = new[] { "Ключ транзации обязателен" };
                else if (request.IdempotencyKey.Length > 255)
                    errors["IdempotencyKey"] = new[] { "Ключ транзации должен быть не длиннее 255 символов" };
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Transaction? oldTransaction = db.Transactions.Where(t => t.UserId == currentUser.Id && t.IdempotencyKey == request.IdempotencyKey).Include(t => t.BoughtItem).FirstOrDefault();
                if (oldTransaction != null)
                {
                    var oldItem = oldTransaction.BoughtItem;
                    var oldPromocode = await db.Promocodes
                        .Where(p => p.ItemId == oldTransaction.BoughtItemId
                                 && p.ClaimedByUserId == currentUser.Id
                                 && p.Status == "CLAIMED")
                        .OrderByDescending(p => p.ClaimedAt)
                        .FirstOrDefaultAsync();
                    if (oldPromocode != null)
                        return Results.Ok(new BuyAnswer(oldItem.Name, oldPromocode.Code, oldPromocode.ClaimedAt));
                    else
                        return Results.InternalServerError();
                }

                if (currentUser.Balance < item.Price)
                    return Results.UnprocessableEntity(new { error = "Недостаточно средств" });

                currentUser.Balance -= item.Price;
                promocode.ClaimedByUserId = currentUser.Id;
                promocode.ClaimedAt = DateTime.UtcNow;
                promocode.Status = "CLAIMED";
                if (item.Price != 0)
                {
                    Transaction transaction = new Transaction();
                    transaction.UserId = currentUser.Id;
                    transaction.Amount = -item.Price;
                    transaction.TransactionType = "STORE_PURCHASE";
                    transaction.BoughtItemId = item.Id;
                    transaction.IdempotencyKey = request.IdempotencyKey;
                    db.Transactions.Add(transaction);
                }
                await db.SaveChangesAsync();
                return Results.Ok(new BuyAnswer(item.Name, promocode.Code, promocode.ClaimedAt));
            }).RequireAuthorization();
            app.MapPost("/api/tasks/{taskId:Guid}/start", async (Guid taskId, ClaimsPrincipal user, sportappContext db) => //-----------------------------
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var task = await db.Tasks.Where(t => t.Id == taskId).Include(t => t.ExerciseInTasks).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                var userTaskExist = await db.UserTasks.AnyAsync(ut => (ut.TaskId == taskId && ut.UserId == currentUser.Id && ut.Status == "IN_PROGRESS"));
                if (userTaskExist)
                    return Results.Conflict(new { error = "Тренировка уже начата" });
                UserTask userTask = new UserTask();
                userTask.Id = Guid.NewGuid();
                userTask.TaskId = task.Id;
                userTask.UserId = currentUser.Id;
                userTask.Status = "IN_PROGRESS";
                userTask.CreatedAt = DateTime.UtcNow;
                userTask.RewardSum = 0;
                db.UserTasks.Add(userTask);

                foreach (var exercise in task.ExerciseInTasks)
                {
                    ExerciseJournal exerciseJournal = new ExerciseJournal();
                    exerciseJournal.UserTaskId = userTask.Id;
                    exerciseJournal.ExerciseId = exercise.ExerciseId;
                    exerciseJournal.Status = "PENDING";
                    exerciseJournal.Calories = 0;
                    db.ExerciseJournals.Add(exerciseJournal);
                }
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPost("/api/tasks/{taskId:Guid}/cancel", async (Guid taskId, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var task = await db.Tasks.Where(t => t.Id == taskId).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                UserTask? userTask = db.UserTasks.Where(ut => ut.UserId == currentUser.Id && ut.TaskId == task.Id && ut.Status == "IN_PROGRESS").Include(ut => ut.ExerciseJournals).FirstOrDefault();
                if (userTask == null)
                    return Results.Conflict(new { error = "Тренировка не начата" });

                userTask.Status = "CANCELLED";
                userTask.EndedAt = DateTime.UtcNow;

                foreach (var exerciseJournal in userTask.ExerciseJournals)
                {
                    exerciseJournal.Status = "SKIPPED";
                }    
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapPatch("/api/tasks/{taskId:Guid}/progress", async (Guid taskId, [FromBody] ProgressRecord request, ClaimsPrincipal user, sportappContext db) =>
            {
                var errors = new Dictionary<string, string[]>();
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var task = await db.Tasks.Where(t => t.Id == taskId).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                UserTask? userTask = db.UserTasks.Where(ut => ut.UserId == currentUser.Id && ut.TaskId == task.Id && ut.Status == "IN_PROGRESS").Include(ut => ut.ExerciseJournals).FirstOrDefault();
                if (userTask == null)
                    return Results.Conflict(new { error = "Тренировка не начата" });
                if (request.ExerciseList == null || request.ExerciseList.Count == 0)
                {
                    return Results.ValidationProblem(new Dictionary<string, string[]>
                    {
                        ["ExerciseList"] = new[] { "Список упражнений не может быть пустым" }
                    });
                }
                string[] avaibleValues = new[] { "PENDING", "COMPLETED", "SKIPPED" };
                List<int> exercises = await db.Exercises.Select(e => e.Id).ToListAsync();
                foreach (var exerciseStatus in request.ExerciseList)
                {
                    if (!exercises.Contains(exerciseStatus.ExerciseId))
                        return Results.NotFound($"Упражнения с номером {exerciseStatus.ExerciseId} не существует");
                    if (!avaibleValues.Contains(exerciseStatus.ExersiceStatus))
                        errors["ExersiceStatus"] = new[] { $"Недопустимый статус {exerciseStatus.ExersiceStatus}" };
                    if (!userTask.ExerciseJournals.Select(ej => ej.ExerciseId).Any(ejId => ejId == exerciseStatus.ExerciseId))
                        errors["ExersiceStatus"] = new[] { $"Упражнения с номером {exerciseStatus.ExerciseId} не существует в задании" };
                }

                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                var exerciseJournals = await db.ExerciseJournals.Include(ej => ej.Exercise).ThenInclude(e => e.ExerciseInTasks).Where(ej => ej.UserTaskId == userTask.Id).ToListAsync();
                foreach (var exerciseStatus in request.ExerciseList)
                {
                    var exerciseJournal = exerciseJournals.Find(ej => ej.ExerciseId == exerciseStatus.ExerciseId);
                    if (exerciseJournal == null)
                        return Results.InternalServerError();
                    var repeats = exerciseJournal.Exercise.ExerciseInTasks
                            .Where(eit => eit.TaskId == userTask.TaskId)
                            .Select(eit => eit.Repeats)
                            .FirstOrDefault();
                    if ((exerciseStatus.ExersiceStatus == "PENDING" || exerciseStatus.ExersiceStatus == "SKIPPED"))
                    {
                        userTask.RewardSum -= exerciseJournal.Status == "COMPLETED" ? exerciseJournal.Exercise.Reward * repeats : 0;
                        exerciseJournal.Calories -= exerciseJournal.Status == "COMPLETED" ? exerciseJournal.Exercise.DefaultCalories * repeats : 0;
                        exerciseJournal.Status = exerciseStatus.ExersiceStatus;
                    }
                    else if (exerciseStatus.ExersiceStatus == "COMPLETED")
                    {
                        userTask.RewardSum += exerciseJournal.Status != "COMPLETED" ? exerciseJournal.Exercise.Reward * repeats : 0;
                        exerciseJournal.Calories += exerciseJournal.Status != "COMPLETED" ? exerciseJournal.Exercise.DefaultCalories * repeats : 0;
                        exerciseJournal.Status = exerciseStatus.ExersiceStatus;
                    }
                }
                await db.SaveChangesAsync();
                return Results.Ok();
            }).RequireAuthorization();
            app.MapGet("/api/tasks/{taskId:Guid}/progress", async (Guid taskId, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var task = await db.Tasks.Where(t => t.Id == taskId).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                UserTask? userTask = db.UserTasks.Where(ut => ut.UserId == currentUser.Id && ut.TaskId == task.Id && ut.Status == "IN_PROGRESS").Include(ut => ut.ExerciseJournals).FirstOrDefault();
                if (userTask == null)
                    return Results.Conflict(new { error = "Тренировка не начата" });
                List<ExerciseProgressAnswer> listProgress = new List<ExerciseProgressAnswer>();
                listProgress = userTask.ExerciseJournals.Select(ej => new ExerciseProgressAnswer(ej.ExerciseId, ej.Status, ej.Calories)).ToList();
                return Results.Ok(new ProgressAnswer(listProgress, userTask.RewardSum));
            }).RequireAuthorization();
            app.MapPost("/api/tasks/{taskId:Guid}/finish", async (Guid taskId, [FromBody] FinishRequest request, ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                var task = await db.Tasks.Where(t => t.Id == taskId).FirstOrDefaultAsync();
                if (task == null)
                    return Results.NotFound();
                UserTask? userTask = db.UserTasks.Where(ut => ut.UserId == currentUser.Id && ut.TaskId == task.Id && ut.Status == "IN_PROGRESS").Include(ut => ut.ExerciseJournals).FirstOrDefault();
                if (userTask == null)
                    return Results.Conflict(new { error = "Тренировка не начата" });
                var errors = new Dictionary<string, string[]>();
                if (string.IsNullOrEmpty(request.IdempotencyKey))
                    errors["IdempotencyKey"] = new[] { "Ключ транзации обязателен" };
                else if (request.IdempotencyKey.Length > 255)
                    errors["IdempotencyKey"] = new[] { "Ключ транзации должен быть не длиннее 255 символов" };
                if (errors.Count > 0)
                    return Results.ValidationProblem(errors);

                Transaction? oldTransaction = db.Transactions.Where(t => t.UserId == currentUser.Id && t.IdempotencyKey == request.IdempotencyKey).Include(t => t.BoughtItem).FirstOrDefault();
                if (oldTransaction != null)
                {
                    return Results.Conflict(new { error = "Задание уже было завершено" });
                }

                userTask.Status = "COMPLETED";
                userTask.EndedAt = DateTime.UtcNow;
                currentUser.Balance += userTask.RewardSum;

                Transaction transaction = new Transaction();
                transaction.UserId = currentUser.Id;
                transaction.Amount = userTask.RewardSum;
                transaction.TransactionType = "TASK_REWARD";
                transaction.EndedUserTaskId = userTask.Id;
                transaction.IdempotencyKey = request.IdempotencyKey;
                db.Transactions.Add(transaction);

                await db.SaveChangesAsync();

                return Results.Ok();
            }).RequireAuthorization();
            app.MapGet("/api/users/me/tasks", async (ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                List<UserTask> userTasks = await db.UserTasks.Include(ut => ut.Task).Include(ut => ut.ExerciseJournals).Where(ut => ut.UserId == currentUser.Id).ToListAsync();
                List<TaskProgressAnswer> taskProgressAnswers = new List<TaskProgressAnswer>();
                foreach(var userTask in userTasks)
                {
                    List<ExerciseProgressAnswer> listProgress = new List<ExerciseProgressAnswer>();
                    listProgress = userTask.ExerciseJournals.Select(ej => new ExerciseProgressAnswer(ej.ExerciseId, ej.Status, ej.Calories)).ToList();
                    taskProgressAnswers.Add(new TaskProgressAnswer(userTask.TaskId, listProgress, userTask.Status, userTask.RewardSum));
                }

                return Results.Ok(taskProgressAnswers);
            }).RequireAuthorization();
            app.MapGet("/api/users/me/items", async (ClaimsPrincipal user, sportappContext db) =>
            {
                var userId = user.FindFirst(ClaimTypes.NameIdentifier)?.Value;
                Guid userGuid;
                if (userId == null || !Guid.TryParse(userId, out userGuid))
                    return Results.InternalServerError();
                User? currentUser = await db.Users.Include(u => u.Promocodes).ThenInclude(p => p.Item).FirstOrDefaultAsync(user_ => user_.Id == userGuid);
                if (currentUser == null)
                    return Results.InternalServerError();
                
                List<BuyAnswer> buyAnswers = new List<BuyAnswer>();
                buyAnswers = currentUser.Promocodes.Select(p => new BuyAnswer(p.Item.Name, p.Code, p.ClaimedAt)).ToList();

                return Results.Ok(buyAnswers);
            }).RequireAuthorization();
            app.Run();
        }
        
        private static string GenerateJwtToken(User user, string secretKey, string issuer, string audience, int jwtExpirationMinutes)
        {
            var claims = new List<Claim>
            {
                new Claim(ClaimTypes.NameIdentifier, user.Id.ToString()),
                new Claim(ClaimTypes.Name, user.Login),
                new Claim(ClaimTypes.Role, user.UserRole)
            };

            var key = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(secretKey));
            var credentials = new SigningCredentials(key, SecurityAlgorithms.HmacSha256);

            var token = new JwtSecurityToken(
                issuer: issuer,
                audience: audience,
                claims: claims,
                expires: DateTime.UtcNow.AddMinutes(jwtExpirationMinutes),
                signingCredentials: credentials
            );

            return new JwtSecurityTokenHandler().WriteToken(token);
        }
    }
}
