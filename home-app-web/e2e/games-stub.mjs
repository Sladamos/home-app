const HOUR = 3_600_000;
const OWN_STEAM_ID = '76561198000000001';
const STEAM_PEOPLE = {
  [OWN_STEAM_ID]: 'Sladamos',
  '76561198000000002': 'kubus_ak',
  '76561198000000003': 'olka',
};
const STRANGERS = Array.from({ length: 8 }, (_, index) => `7656119800000010${index}`);
const CS_MATCHES = [
  {
    id: 'cs-1',
    hoursAgo: 2,
    map: 'de_mirage',
    source: 'matchmaking',
    rank: 15400,
    own: 13,
    other: 9,
    kills: 24,
  },
  {
    id: 'cs-2',
    hoursAgo: 30,
    map: 'de_nuke',
    source: 'faceit',
    rank: 1321,
    own: 8,
    other: 13,
    kills: 12,
  },
  {
    id: 'cs-3',
    hoursAgo: 80,
    map: 'de_mirage',
    source: 'matchmaking',
    rank: 15150,
    own: 13,
    other: 11,
    kills: 20,
  },
  {
    id: 'cs-4',
    hoursAgo: 900,
    map: 'de_dust2',
    source: 'matchmaking',
    rank: 14900,
    own: 10,
    other: 13,
    kills: 15,
  },
  {
    id: 'cs-5',
    hoursAgo: 1000,
    map: 'de_inferno',
    source: 'matchmaking_competitive',
    rank: 14,
    own: 13,
    other: 7,
    kills: 18,
  },
];

const LOL_ACCOUNTS = {
  'sladamos/eune': { puuid: 'p-sladamos', icon: 29, level: 312, server: 'eune' },
  'chomik/2137': { puuid: 'p-chomik', icon: 7, level: 88, server: 'euw' },
};
const LOL_RANKS = {
  'p-sladamos': [
    {
      queueType: 'RANKED_SOLO_5x5',
      tier: 'GOLD',
      rank: 'III',
      leaguePoints: 83,
      wins: 41,
      losses: 37,
    },
    {
      queueType: 'RANKED_FLEX_SR',
      tier: 'SILVER',
      rank: 'I',
      leaguePoints: 12,
      wins: 9,
      losses: 11,
    },
  ],
  'p-chomik': [
    {
      queueType: 'RANKED_SOLO_5x5',
      tier: 'SILVER',
      rank: 'II',
      leaguePoints: 40,
      wins: 20,
      losses: 22,
    },
  ],
};
const CHAMPIONS = { 222: 'Jinx', 412: 'Thresh', 99: 'Lux', 103: 'Ahri', 86: 'Garen' };
const ITEMS = Object.fromEntries(
  [
    [6672, 'Pogromca Krakenów', ['Damage', 'AttackSpeed', 'OnHit'], 3100],
    [3031, 'Ostrze Nieskończoności', ['Damage', 'CriticalStrike'], 3450],
    [3094, 'Ogniste Działo', ['AttackSpeed', 'CriticalStrike'], 2650],
    [3036, 'Pozdrowienia Lorda Dominika', ['Damage', 'ArmorPenetration'], 3000],
    [3006, 'Nagolenniki Berserkera', ['Boots', 'AttackSpeed'], 1100],
    [1055, 'Ostrze Dorana', ['Damage', 'LifeSteal'], 450],
    [2003, 'Mikstura Zdrowia', ['Consumable'], 50],
    [3340, 'Totem Ukrycia', ['Trinket'], 0],
  ].map(([id, name, tags, total]) => [
    String(id),
    { name, tags, gold: { total, purchasable: true }, maps: { 11: true } },
  ]),
);
const LOL_GAMES = [
  { id: 'EUN1_3', hoursAgo: 3, queue: 420, champion: 222, win: true, kills: 12, multikill: 4 },
  { id: 'EUN1_2', hoursAgo: 26, queue: 420, champion: 222, win: false, kills: 3, multikill: 1 },
  { id: 'EUN1_1', hoursAgo: 50, queue: 450, champion: 99, win: true, kills: 9, multikill: 2 },
];

function steamAnswer(url) {
  const query = url.searchParams;
  if (query.get('key') === 'refused-steam-key') {
    return { status: 403 };
  }
  if (url.pathname.endsWith('/ISteamUser/ResolveVanityURL/v1/')) {
    const found = query.get('vanityurl') === 'sladamos';
    return { body: { response: found ? { success: 1, steamid: OWN_STEAM_ID } : { success: 42 } } };
  }
  if (url.pathname.endsWith('/ISteamUser/GetPlayerSummaries/v2/')) {
    const players = (query.get('steamids') ?? '').split(',').map((steamid) => ({
      steamid,
      personaname: STEAM_PEOPLE[steamid] ?? `gracz${steamid.slice(-2)}`,
      avatarfull: `${url.origin}/pictures/steam-${steamid}.jpg`,
    }));
    return { body: { response: { players } } };
  }
  if (url.pathname.endsWith('/IPlayerService/GetOwnedGames/v1/')) {
    return {
      body: {
        response: { games: [{ appid: 730, playtime_forever: 54_000, playtime_2weeks: 720 }] },
      },
    };
  }
  if (url.pathname.endsWith('/ISteamUserStats/GetUserStatsForGame/v2/')) {
    const stats = {
      total_kills: 30_000,
      total_deaths: 25_000,
      total_kills_headshot: 12_000,
      total_wins: 900,
      total_rounds_played: 40_000,
      total_mvps: 2_000,
      total_kills_ak47: 9_000,
      total_kills_awp: 3_000,
      total_kills_m4a1: 4_500,
    };
    const list = Object.entries(stats).map(([name, value]) => ({ name, value }));
    return { body: { playerstats: { stats: list } } };
  }
  return undefined;
}

function csHabits(steam64_id, index) {
  if (steam64_id === OWN_STEAM_ID) {
    return {
      utility_on_death_avg: 320,
      trade_kill_opportunities: 6,
      trade_kills_success_percentage: 0.25,
      counter_strafing_shots_all: 60,
      counter_strafing_shots_good_ratio: 0.7,
      preaim: 9.8,
      flashbang_thrown: 4,
      flashbang_hit_friend: 2,
      reaction_time: 0.62,
      shots_fired: 300,
      accuracy_head: 0.2,
      spray_accuracy: 0.24,
      shots_fired_enemy_spotted: 200,
      accuracy_enemy_spotted: 0.3,
      flashbang_hit_foe: 3,
      flashbang_hit_foe_avg_duration: 2.9,
    };
  }
  return {
    utility_on_death_avg: 150 + index * 10,
    trade_kill_opportunities: 5,
    trade_kills_success_percentage: 0.45 + index * 0.02,
    counter_strafing_shots_all: 70,
    counter_strafing_shots_good_ratio: 0.78 + index * 0.01,
    preaim: 7 + index * 0.2,
    flashbang_thrown: 5,
    flashbang_hit_friend: index % 2,
    reaction_time: 0.5 + index * 0.01,
    shots_fired: 320,
    accuracy_head: 0.22 + index * 0.01,
    spray_accuracy: 0.3 + index * 0.01,
    shots_fired_enemy_spotted: 210,
    accuracy_enemy_spotted: 0.33 + index * 0.01,
    flashbang_hit_foe: 4,
    flashbang_hit_foe_avg_duration: 2 + index * 0.1,
  };
}

function csPlayer(steam64_id, team, kills) {
  return {
    ...csHabits(steam64_id, kills % 9),
    steam64_id,
    name: STEAM_PEOPLE[steam64_id] ?? `gracz${steam64_id.slice(-2)}`,
    initial_team_number: team,
    total_kills: kills,
    total_deaths: 14,
    total_assists: 5,
    dpr: 80 + kills,
    total_hs_kills: Math.round(kills / 2),
    multi3k: 1,
    multi4k: kills > 20 ? 1 : 0,
    multi5k: 0,
    mvps: 3,
  };
}

function csMatchDetails(match, now) {
  const allies = ['76561198000000002', '76561198000000003', STRANGERS[0], STRANGERS[1]];
  return {
    id: match.id,
    finished_at: new Date(now - match.hoursAgo * HOUR).toISOString(),
    map_name: match.map,
    team_scores: [
      { team_number: 2, score: match.own },
      { team_number: 3, score: match.other },
    ],
    stats: [
      csPlayer(OWN_STEAM_ID, 2, match.kills),
      ...allies.map((steamId, index) => csPlayer(steamId, 2, 10 + index)),
      ...STRANGERS.slice(2, 7).map((steamId, index) => csPlayer(steamId, 3, 8 + index)),
    ],
  };
}

function leetifyAnswer(url, key) {
  if (key === 'refused-leetify-key') {
    return { status: 401 };
  }
  if (url.searchParams.get('steam64_id') !== OWN_STEAM_ID) {
    return { status: 404 };
  }
  const now = Date.now();
  if (url.pathname.endsWith('/v3/profile/matches')) {
    return { body: CS_MATCHES.map((match) => csMatchDetails(match, now)) };
  }
  if (url.pathname.endsWith('/v3/profile')) {
    return {
      body: {
        ranks: { premier: 15400, faceit: 6, faceit_elo: 1321 },
        rating: { aim: 72.5, positioning: 55.1, utility: 40.2, clutch: 61.3, opening: 48.9 },
        recent_matches: CS_MATCHES.map((match) => ({
          id: match.id,
          finished_at: new Date(now - match.hoursAgo * HOUR).toISOString(),
          data_source: match.source,
          rank: match.rank,
          map_name: match.map,
        })),
      },
    };
  }
  return undefined;
}

function lolParticipant(puuid, more) {
  return {
    puuid,
    riotIdGameName: more.name,
    riotIdTagline: more.tag ?? 'EUNE',
    profileIcon: 29,
    championId: more.champion,
    teamId: more.team,
    win: more.win,
    teamPosition: more.position ?? 'BOTTOM',
    item0: 3031,
    item1: 3006,
    item6: 3340,
    summoner1Id: 4,
    summoner2Id: 7,
    perks: { styles: [{ selections: [{ perk: 8005 }] }] },
    kills: more.kills ?? 4,
    deaths: 5,
    assists: 6,
    totalMinionsKilled: 180,
    neutralMinionsKilled: 10,
    totalDamageDealtToChampions: 20_000 + (more.kills ?? 4) * 1000,
    visionScore: 20,
    largestMultiKill: more.multikill ?? 1,
  };
}

function lolGame(game, now) {
  const others = [412, 103, 86, 99].filter((champion) => champion !== game.champion);
  return {
    metadata: { matchId: game.id },
    info: {
      gameEndTimestamp: now - game.hoursAgo * HOUR,
      queueId: game.queue,
      gameDuration: 1800,
      participants: [
        lolParticipant('p-sladamos', {
          name: 'Sladamos',
          champion: game.champion,
          team: 100,
          win: game.win,
          kills: game.kills,
          multikill: game.multikill,
        }),
        lolParticipant('p-kuba', {
          name: 'Kuba',
          champion: 412,
          team: 100,
          win: game.win,
          position: 'UTILITY',
        }),
        ...others.slice(0, 3).map((champion, index) =>
          lolParticipant(`p-ally-${game.id}-${index}`, {
            name: `Ally${game.id.slice(-1)}${index}`,
            champion,
            team: 100,
            win: game.win,
          }),
        ),
        ...[86, 103, 412, 99, 222].map((champion, index) =>
          lolParticipant(`p-rival-${game.id}-${index}`, {
            name: `Rival${game.id.slice(-1)}${index}`,
            champion,
            team: 200,
            win: !game.win,
          }),
        ),
      ],
    },
  };
}

const PRO_GAMES = ['EUW1_901', 'EUW1_902', 'EUW1_903', 'EUW1_904'];

function proPlayer(participantId, more) {
  return {
    participantId,
    championId: more.champion,
    teamPosition: more.position,
    teamId: more.team,
    win: more.win,
    item0: more.items[0] ?? 0,
    item1: more.items[1] ?? 0,
    item2: more.items[2] ?? 0,
    item3: more.items[3] ?? 0,
    item4: more.items[4] ?? 0,
    item5: more.items[5] ?? 0,
    item6: 3340,
    summoner1Id: 4,
    summoner2Id: 7,
    perks: {
      statPerks: { offense: 5005, flex: 5008, defense: 5011 },
      styles: [
        {
          style: 8000,
          selections: [{ perk: 8005 }, { perk: 9111 }, { perk: 9104 }, { perk: 8014 }],
        },
        { style: 8100, selections: [{ perk: 8139 }, { perk: 8135 }] },
      ],
    },
  };
}

function proAnswer(path, now) {
  const ladder = path.match(
    /^\/riot-pro-(euw|kr)\/lol\/league\/v4\/(\w+)\/by-queue\/RANKED_SOLO_5x5$/,
  );
  if (ladder) {
    const entries =
      ladder[2] === 'challengerleagues'
        ? [{ puuid: `pro-${ladder[1]}-1`, leaguePoints: 1500 }]
        : [];
    return { body: { entries } };
  }
  const ids = path.match(/\/lol\/match\/v5\/matches\/by-puuid\/(pro-[a-z]+-\d)\/ids$/);
  if (ids) {
    return { body: ids[1] === 'pro-euw-1' ? PRO_GAMES : [] };
  }
  const timeline = path.match(/\/lol\/match\/v5\/matches\/(EUW1_90\d)\/timeline$/);
  if (timeline) {
    const bought = [1055, 2003, 6672, 3006, 3031, 3094, 3036];
    return {
      body: {
        info: {
          frames: [
            {
              events: [
                ...bought.map((itemId, index) => ({
                  type: 'ITEM_PURCHASED',
                  participantId: 1,
                  itemId,
                  timestamp: index < 2 ? 5000 : 300_000 * index,
                })),
                ...'131213241212343343'.split('').map((slot) => ({
                  type: 'SKILL_LEVEL_UP',
                  participantId: 1,
                  skillSlot: Number(slot),
                  levelUpType: 'NORMAL',
                })),
              ],
            },
          ],
        },
      },
    };
  }
  const match = path.match(/\/lol\/match\/v5\/matches\/(EUW1_90\d)$/);
  if (match) {
    return {
      body: {
        info: {
          queueId: 420,
          gameVersion: '15.1.600.1234',
          gameEndTimestamp: now - HOUR,
          participants: [
            proPlayer(1, {
              champion: 222,
              position: 'BOTTOM',
              team: 100,
              win: match[1] !== 'EUW1_904',
              items: [6672, 3006, 3031, 3094, 3036],
            }),
            proPlayer(2, { champion: 86, position: 'BOTTOM', team: 200, win: false, items: [] }),
          ],
        },
      },
    };
  }
  return undefined;
}

function riotAnswer(url) {
  const path = decodeURIComponent(url.pathname);
  if (path.startsWith('/riot-pro-')) {
    return proAnswer(path, Date.now());
  }
  const now = Date.now();
  const account = path.match(/\/riot\/account\/v1\/accounts\/by-riot-id\/([^/]+)\/([^/]+)$/);
  if (account) {
    const found = LOL_ACCOUNTS[`${account[1]}/${account[2]}`.toLowerCase()];
    return found
      ? { body: { puuid: found.puuid, gameName: account[1], tagLine: account[2] } }
      : { status: 404 };
  }
  const summoner = path.match(/\/lol\/summoner\/v4\/summoners\/by-puuid\/(.+)$/);
  if (summoner) {
    const found = Object.values(LOL_ACCOUNTS).find((one) => one.puuid === summoner[1]);
    return found
      ? { body: { profileIconId: found.icon, summonerLevel: found.level } }
      : { status: 404 };
  }
  const entries = path.match(/\/lol\/league\/v4\/entries\/by-puuid\/(.+)$/);
  if (entries) {
    return { body: LOL_RANKS[entries[1]] ?? [] };
  }
  const ids = path.match(/\/lol\/match\/v5\/matches\/by-puuid\/(.+)\/ids$/);
  if (ids) {
    return { body: ids[1] === 'p-sladamos' ? LOL_GAMES.map((game) => game.id) : [] };
  }
  const match = path.match(/\/lol\/match\/v5\/matches\/([A-Z0-9_]+)$/);
  if (match) {
    const game = LOL_GAMES.find((one) => one.id === match[1]);
    return game ? { body: lolGame(game, now) } : { status: 404 };
  }
  if (path.includes('/lol/champion-mastery/v4/champion-masteries/by-puuid/p-sladamos/top')) {
    return { body: [{ championId: 222, championLevel: 14, championPoints: 182_000 }] };
  }
  if (path.includes('/lol/champion-mastery/')) {
    return { body: [] };
  }
  const live = path.match(/\/lol\/spectator\/v5\/active-games\/by-summoner\/(.+)$/);
  if (live) {
    return live[1] === 'p-chomik'
      ? {
          body: {
            gameQueueConfigId: 420,
            gameStartTime: now - 14 * 60_000,
            participants: [
              {
                puuid: 'p-chomik',
                riotId: 'Chomik#2137',
                championId: 103,
                teamId: 100,
                profileIconId: 7,
                spell1Id: 4,
                spell2Id: 14,
              },
              {
                puuid: 'p-sladamos',
                riotId: 'Sladamos#EUNE',
                championId: 222,
                teamId: 100,
                profileIconId: 29,
              },
              {
                puuid: 'p-live-rival',
                riotId: 'Obcy#EUW',
                championId: 86,
                teamId: 200,
                profileIconId: 1,
              },
            ],
          },
        }
      : { status: 404 };
  }
  return undefined;
}

function picturesAnswer(url) {
  if (url.pathname.endsWith('/api/versions.json')) {
    return { body: ['15.1.1'] };
  }
  if (url.pathname.endsWith('/data/en_US/champion.json')) {
    const data = Object.fromEntries(
      Object.entries(CHAMPIONS).map(([key, name]) => [
        name,
        { key, id: name, name, info: { attack: 8, magic: 2 } },
      ]),
    );
    return { body: { data } };
  }
  if (url.pathname.endsWith('/data/en_US/summoner.json')) {
    return {
      body: {
        data: {
          SummonerFlash: { key: '4', id: 'SummonerFlash' },
          SummonerHeal: { key: '7', id: 'SummonerHeal' },
        },
      },
    };
  }
  if (url.pathname.endsWith('/data/pl_PL/runesReforged.json')) {
    return {
      body: [
        {
          id: 8000,
          name: 'Precyzja',
          icon: 'perk-images/Styles/7201_Precision.png',
          slots: [
            {
              runes: [
                {
                  id: 8005,
                  name: 'Atak Błyskawiczny',
                  icon: 'perk-images/Styles/Precision/PressTheAttack.png',
                },
              ],
            },
          ],
        },
      ],
    };
  }
  if (url.pathname.endsWith('/data/pl_PL/item.json')) {
    return { body: { data: ITEMS } };
  }
  return undefined;
}

export function isGamePicture(url) {
  return (
    url.pathname.startsWith('/pictures/') ||
    url.pathname.startsWith('/crests/') ||
    (url.pathname.startsWith('/ddragon/cdn/') && /\.(png|jpg)$/.test(url.pathname))
  );
}

export function gamesAnswer(url, key) {
  if (url.pathname.startsWith('/steam/')) {
    return steamAnswer(url);
  }
  if (url.pathname.startsWith('/leetify/')) {
    return leetifyAnswer(url, key);
  }
  if (url.pathname.startsWith('/riot-')) {
    return key === 'RGAPI-e2e-key' ? riotAnswer(url) : { status: 403 };
  }
  if (url.pathname.startsWith('/ddragon/')) {
    return picturesAnswer(url);
  }
  return undefined;
}
