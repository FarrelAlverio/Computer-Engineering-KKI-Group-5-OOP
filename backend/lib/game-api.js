import { createHash, randomBytes, scrypt, timingSafeEqual } from "node:crypto";
import { promisify } from "node:util";

const derive = promisify(scrypt);
const dummyHash = "0".repeat(32) + ":" + "0".repeat(128);
let client;

async function database() {
    const { neon } = await import("@neondatabase/serverless");
    return client ??= neon(process.env.DATABASE_URL);
}

function endpoint(handler) {
    return async (req, res) => {
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("Vary", "Origin");
        const origin = req.headers.origin;
        const webOrigins = (process.env.YEEZKI_WEB_ORIGINS ?? "").split(",").map(value => value.trim());
        const allowedOrigin = origin && webOrigins.includes(origin);
        if (allowedOrigin) {
            res.setHeader("Access-Control-Allow-Origin", origin);
            res.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS");
            res.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
        }
        if (req.method === "OPTIONS") return res.status(allowedOrigin ? 204 : 403).end();
        try {
            await handler(req, res);
        } catch (error) {
            console.error("Game API request failed", error.code ?? error.name);
            res.status(500).json({ error: "Server unavailable" });
        }
    };
}

function method(req, res, allowed) {
    if (allowed.includes(req.method)) return true;
    res.setHeader("Allow", allowed.join(", "));
    res.status(405).json({ error: "Method not allowed" });
    return false;
}

const tokenHash = token => createHash("sha256").update(token).digest("hex");

export function auth(register) {
    return endpoint(async (req, res) => {
        if (!method(req, res, ["POST"])) return;
        const { username, password } = req.body ?? {};
        const name = typeof username === "string" ? username.trim() : "";
        if (!/^[a-zA-Z0-9_]{3,24}$/.test(name) ||
            typeof password !== "string" || password.length < 8 || password.length > 128) {
            return res.status(400).json({ error: "Check your account details" });
        }

        const sql = await database();
        let account;
        if (register) {
            const salt = randomBytes(16).toString("hex");
            const hash = (await derive(password, salt, 64)).toString("hex");
            [account] = await sql`
                INSERT INTO game_accounts (username, password_hash)
                VALUES (${name}, ${salt + ":" + hash})
                ON CONFLICT (lower(username)) DO NOTHING
                RETURNING id, username
            `;
            if (!account) return res.status(409).json({ error: "Username already taken" });
        } else {
            [account] = await sql`SELECT id, username, password_hash FROM game_accounts WHERE lower(username) = ${name.toLowerCase()}`;
            const [salt, hash] = (account?.password_hash ?? dummyHash).split(":");
            const matches = timingSafeEqual(await derive(password, salt, 64), Buffer.from(hash, "hex"));
            if (!matches || !account) return res.status(401).json({ error: "Invalid username or password" });
        }

        const token = randomBytes(32).toString("hex");
        await sql.transaction([
            sql`DELETE FROM game_sessions WHERE account_id = ${account.id} AND expires_at <= now()`,
            sql`INSERT INTO game_sessions (token_hash, account_id, expires_at)
                VALUES (${tokenHash(token)}, ${account.id}, now() + interval '7 days')`
        ]);
        res.status(register ? 201 : 200).json({
            token,
            user: { username: account.username }
        });
    });
}

function validProgress(data) {
    return data && [1, 2].includes(data.playerCount ?? 1) &&
        Array.isArray(data.characters ?? [0]) &&
        (data.characters ?? [0]).length === (data.playerCount ?? 1) &&
        (data.characters ?? [0]).every(value => Number.isInteger(value) && value >= 0 && value < 10) &&
        (data.runId == null || (typeof data.runId === "string" &&
            /^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/.test(data.runId))) &&
        (data.skinIds == null || (Array.isArray(data.skinIds) &&
            data.skinIds.length === data.playerCount && data.skinIds.every(id =>
                id === "striped_jacket" || id === "red_suit" || skinPrices.has(id)))) &&
        Array.isArray(data.collected) && [7, 30, 32].includes(data.collected.length) &&
        data.collected.every(value => typeof value === "boolean") &&
        typeof (data.completed ?? false) === "boolean" &&
        Number.isSafeInteger(data.finishedMillis ?? 0) && (data.finishedMillis ?? 0) >= 0;
}

export const progress = endpoint(async (req, res) => {
    if (!method(req, res, ["GET", "PUT"])) return;
    const match = /^Bearer ([a-f0-9]{64})$/.exec(req.headers.authorization ?? "");
    if (!match) return res.status(401).json({ error: "Sign in to access your progress" });
    const sql = await database();
    const [session] = await sql`
        SELECT account_id FROM game_sessions
        WHERE token_hash = ${tokenHash(match[1])} AND expires_at > now()
    `;
    if (!session) return res.status(401).json({ error: "Session expired. Sign in again" });
    if (req.method === "PUT") {
        const data = req.body;
        if (!validProgress(data)) return res.status(400).json({ error: "Invalid game progress" });
        const { playerCount, characters, collected, completed, finishedMillis, runId, skinIds } = data;
        const snapshot = JSON.stringify({ playerCount, characters, collected, completed, finishedMillis, runId, skinIds });
        const [saved] = await sql`
            WITH saved AS (
                UPDATE game_accounts SET progress = ${snapshot}::jsonb
                WHERE id = ${session.account_id}
                RETURNING id, progress
            ), best AS (
                INSERT INTO game_best_times (account_id, mode, millis)
                SELECT id, ${playerCount === 2 ? "coop" : "solo"}, ${finishedMillis ?? 0}
                FROM saved
                WHERE ${completed === true && finishedMillis > 0}::boolean
                ON CONFLICT (account_id, mode) DO UPDATE
                SET millis = LEAST(game_best_times.millis, EXCLUDED.millis)
            )
            SELECT progress FROM saved
        `;
        return res.status(200).json(saved);
    }

    const [account] = await sql`SELECT progress FROM game_accounts WHERE id = ${session.account_id}`;
    res.status(200).json(account);
});

export const scores = endpoint(async (req, res) => {
    if (!method(req, res, ["GET"])) return;
    const mode = req.query.mode;
    if (mode !== "solo" && mode !== "coop") {
        return res.status(400).json({ error: "Invalid speedrun mode" });
    }
    const sql = await database();
    const rows = await sql`
        SELECT game_accounts.username, game_best_times.millis
        FROM game_best_times
        JOIN game_accounts ON game_accounts.id = game_best_times.account_id
        WHERE game_best_times.mode = ${mode}
        ORDER BY game_best_times.millis, game_best_times.account_id
        LIMIT 10
    `;
    res.setHeader("Content-Type", "text/plain; charset=utf-8");
    res.status(200).send(rows.map(({ username, millis }, index) => {
        const time = Number(millis);
        const minutes = String(Math.floor(time / 60000)).padStart(2, "0");
        const seconds = String(Math.floor(time / 1000) % 60).padStart(2, "0");
        const fraction = String(time % 1000).padStart(3, "0");
        return `${index + 1}. ${username}  ${minutes}:${seconds}.${fraction}`;
    }).join("\n"));
});

const skinPrices = new Map([["stunt_suit", 30], ["shutter_shades", 60], ["yeezus_mask", 90]]);

export const wallet = endpoint(async (req, res) => {
    if (!method(req, res, ["GET", "POST"])) return;
    const match = /^Bearer ([a-f0-9]{64})$/.exec(req.headers.authorization ?? "");
    if (!match) return res.status(401).json({ error: "Sign in to access your wallet" });
    const sql = await database();
    const [session] = await sql`SELECT account_id FROM game_sessions
        WHERE token_hash = ${tokenHash(match[1])} AND expires_at > now()`;
    if (!session) return res.status(401).json({ error: "Session expired. Sign in again" });
    const id = session.account_id;
    if (req.method === "POST") {
        const { runId, coinId, skin } = req.body ?? {};
        if (skin !== undefined) {
            const price = skinPrices.get(skin);
            if (!price) return res.status(400).json({ error: "Unknown skin" });
            const [bought] = await sql`UPDATE game_accounts
                SET coin_balance = coin_balance - ${price}, unlocked_skins = array_append(unlocked_skins, ${skin}::text)
                WHERE id = ${id} AND coin_balance >= ${price} AND NOT (${skin}::text = ANY(unlocked_skins))
                RETURNING id`;
            if (!bought) {
                const [owned] = await sql`SELECT id FROM game_accounts WHERE id = ${id} AND ${skin}::text = ANY(unlocked_skins)`;
                if (!owned) return res.status(409).json({ error: "Not enough coins" });
            }
        } else {
            if (typeof runId !== "string" || !/^[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}$/.test(runId)
                || !Number.isInteger(coinId) || coinId < 0 || coinId >= 30)
                return res.status(400).json({ error: "Invalid coin pickup" });
            await sql`WITH pickup AS (
                INSERT INTO game_coin_pickups (account_id, run_id, coin_id)
                VALUES (${id}, ${runId}::uuid, ${coinId})
                ON CONFLICT DO NOTHING RETURNING account_id
            )
            UPDATE game_accounts SET coin_balance = coin_balance + 1
            FROM pickup WHERE id = pickup.account_id`;
        }
    }
    const [account] = await sql`SELECT coin_balance AS balance, unlocked_skins AS unlocked FROM game_accounts WHERE id = ${id}`;
    res.status(200).json(account);
});
