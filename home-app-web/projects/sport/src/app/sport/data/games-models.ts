export type GameKey = 'STEAM' | 'LEETIFY' | 'RIOT';
export type LolServer = 'EUNE' | 'EUW';
export const LOL_SERVERS: readonly LolServer[] = ['EUNE', 'EUW'];
export type LolQueue = 'SOLO' | 'FLEX' | 'ARAM' | 'NORMAL' | 'ARENA' | 'OTHER';
export const LOL_TIERS = [
  'IRON',
  'BRONZE',
  'SILVER',
  'GOLD',
  'PLATINUM',
  'EMERALD',
  'DIAMOND',
  'MASTER',
  'GRANDMASTER',
  'CHALLENGER',
] as const;
export type LolTier = (typeof LOL_TIERS)[number];
export const CS_SOURCES = ['PREMIER', 'FACEIT', 'COMPETITIVE', 'WINGMAN', 'OTHER'] as const;
export type CsSource = (typeof CS_SOURCES)[number];
export type CsOutcome = 'WIN' | 'LOSS' | 'TIE';

export interface LolAccount {
  readonly riotId: string;
  readonly server: LolServer;
}

export interface GamesSettings {
  readonly keys: readonly GameKey[];
  readonly steamId: string | null;
  readonly lolAccounts: readonly LolAccount[];
}

export interface CsProfile {
  readonly steamId: string;
  readonly name: string;
  readonly avatar: string;
  readonly hours: number;
  readonly hoursTwoWeeks: number;
}

export interface CsLifetime {
  readonly kills: number;
  readonly deaths: number;
  readonly headshotKills: number;
  readonly wins: number;
  readonly rounds: number;
  readonly mvps: number;
  readonly shotsFired: number;
  readonly shotsHit: number;
  readonly damage: number;
  readonly plantedBombs: number;
  readonly defusedBombs: number;
}

export interface CsWeapon {
  readonly weapon: string;
  readonly kills: number;
}

export interface CsSkills {
  readonly aim: number;
  readonly positioning: number;
  readonly utility: number;
  readonly clutch: number;
  readonly opening: number;
}

export interface CsRanks {
  readonly premier: number | null;
  readonly premierBest: number | null;
  readonly faceitLevel: number | null;
  readonly faceitElo: number | null;
  readonly skills: CsSkills | null;
}

export interface CsPlayer {
  readonly steamId: string;
  readonly name: string;
  readonly avatar: string;
  readonly own: boolean;
  readonly ally: boolean;
  readonly mate: boolean;
  readonly kills: number;
  readonly deaths: number;
  readonly assists: number;
  readonly damagePerRound: number;
  readonly headshotShare: number;
}

export interface CsMatch {
  readonly id: string;
  readonly finishedAt: string;
  readonly source: CsSource;
  readonly map: string;
  readonly outcome: CsOutcome;
  readonly ownScore: number;
  readonly otherScore: number;
  readonly kills: number;
  readonly deaths: number;
  readonly assists: number;
  readonly damagePerRound: number;
  readonly headshotShare: number;
  readonly rank: number | null;
  readonly rankChange: number | null;
  readonly players: readonly CsPlayer[];
}

export interface CsMate {
  readonly steamId: string;
  readonly name: string;
  readonly avatar: string;
  readonly matches: number;
  readonly wins: number;
  readonly kills: number;
  readonly deaths: number;
  readonly lastAt: string;
}

export interface CsMultikills {
  readonly three: number;
  readonly four: number;
  readonly five: number;
}

export const CS_HABITS = [
  'UTILITY_ON_DEATH',
  'REFRAGS',
  'COUNTER_STRAFING',
  'CROSSHAIR_PLACEMENT',
  'TEAMFLASHES',
  'REACTION_TIME',
  'HEADSHOT_ACCURACY',
  'SPRAY_ACCURACY',
  'SPOTTED_ACCURACY',
  'ENEMY_FLASHES',
] as const;
export type CsHabitName = (typeof CS_HABITS)[number];
export type CsHabitTrend = 'IMPROVING' | 'STEADY' | 'WORSENING' | 'UNKNOWN';

export interface CsHabit {
  readonly habit: CsHabitName;
  readonly you: number;
  readonly level: number;
  readonly pro: number | null;
  readonly lowest: number;
  readonly highest: number;
  readonly lowerIsBetter: boolean;
  readonly trend: CsHabitTrend;
  readonly recent: readonly number[];
}

export interface CsHabits {
  readonly weaknesses: readonly CsHabit[];
  readonly strengths: readonly CsHabit[];
  readonly proPlayers: number;
}

export interface CsRecord {
  readonly readAt: string;
  readonly profile: CsProfile;
  readonly lifetime: CsLifetime | null;
  readonly weapons: readonly CsWeapon[];
  readonly killsPerDeathChange: number | null;
  readonly leetifyKnows: boolean;
  readonly ranks: CsRanks | null;
  readonly matches: readonly CsMatch[];
  readonly mates: readonly CsMate[];
  readonly multikills: CsMultikills;
  readonly habits: CsHabits;
}

export interface LolRank {
  readonly queue: LolQueue;
  readonly tier: LolTier;
  readonly division: string;
  readonly points: number;
  readonly wins: number;
  readonly losses: number;
  readonly crest: string;
}

export interface LolLive {
  readonly queue: LolQueue;
  readonly startedAt: string;
  readonly champion: string;
  readonly championPicture: string;
}

export interface LolAccountState {
  readonly riotId: string;
  readonly server: LolServer;
  readonly icon: string;
  readonly level: number | null;
  readonly ranks: readonly LolRank[];
  readonly live: LolLive | null;
  readonly problem: string | null;
}

export interface LolMate {
  readonly riotId: string;
  readonly icon: string;
}

export interface LolGame {
  readonly id: string;
  readonly riotId: string;
  readonly server: LolServer;
  readonly playedAt: string;
  readonly queue: LolQueue;
  readonly seconds: number;
  readonly champion: string;
  readonly championPicture: string;
  readonly splash: string;
  readonly position: string;
  readonly win: boolean;
  readonly kills: number;
  readonly deaths: number;
  readonly assists: number;
  readonly minions: number;
  readonly points: number | null;
  readonly badge: 'MVP' | 'ACE' | null;
  readonly multikill: 'TRIPLE' | 'QUADRA' | 'PENTA' | null;
  readonly mates: readonly LolMate[];
}

export interface LolMastery {
  readonly riotId: string;
  readonly champion: string;
  readonly picture: string;
  readonly level: number;
  readonly points: number;
}

export interface LolRankPoint {
  readonly riotId: string;
  readonly queue: LolQueue;
  readonly at: string;
  readonly score: number;
  readonly tier: LolTier;
  readonly division: string;
  readonly points: number;
}

export interface LolRecord {
  readonly readAt: string;
  readonly accounts: readonly LolAccountState[];
  readonly games: readonly LolGame[];
  readonly masteries: readonly LolMastery[];
  readonly rankHistory: readonly LolRankPoint[];
}

export interface LolMatchPlayer {
  readonly riotId: string;
  readonly icon: string;
  readonly team: number;
  readonly win: boolean;
  readonly own: boolean;
  readonly champion: string;
  readonly championPicture: string;
  readonly items: readonly string[];
  readonly spells: readonly string[];
  readonly keystone: string;
  readonly kills: number;
  readonly deaths: number;
  readonly assists: number;
  readonly damage: number;
  readonly vision: number;
  readonly minions: number;
  readonly rank: LolRank | null;
}

export interface LolPicture {
  readonly id: number;
  readonly name: string;
  readonly picture: string;
}

export interface LolPick {
  readonly championId: number;
  readonly name: string;
  readonly picture: string;
}

export interface LolBuild {
  readonly items: readonly LolPicture[];
  readonly boots: LolPicture | null;
  readonly games: number;
  readonly winShare: number;
}

export interface LolOptionalItem {
  readonly item: LolPicture;
  readonly share: number;
  readonly fits: boolean;
  readonly against: LolPick | null;
  readonly againstShare: number;
}

export interface LolRunePage {
  readonly primaryStyle: LolPicture;
  readonly primary: readonly LolPicture[];
  readonly subStyle: LolPicture;
  readonly sub: readonly LolPicture[];
  readonly shards: readonly LolPicture[];
  readonly games: number;
  readonly winShare: number;
}

export interface LolCheckedItem {
  readonly item: LolPicture;
  readonly fits: boolean;
}

export interface LolBuildCheck {
  readonly items: readonly LolCheckedItem[];
  readonly missed: readonly LolOptionalItem[];
}

export interface LolBuildAdvice {
  readonly patch: string;
  readonly olderPatch: boolean;
  readonly games: number;
  readonly rivalGames: number;
  readonly position: string;
  readonly you: LolPick;
  readonly rival: LolPick | null;
  readonly builds: readonly LolBuild[];
  readonly start: readonly LolPicture[];
  readonly defensive: readonly LolOptionalItem[];
  readonly offensive: readonly LolOptionalItem[];
  readonly runes: readonly LolRunePage[];
  readonly spells: readonly LolPicture[];
  readonly skillOrder: readonly string[];
  readonly firstSkills: readonly string[];
  readonly yours: LolBuildCheck | null;
}

export interface LolMatch {
  readonly id: string;
  readonly queue: LolQueue;
  readonly playedAt: string;
  readonly seconds: number;
  readonly splash: string;
  readonly players: readonly LolMatchPlayer[];
  readonly build: LolBuildAdvice | null;
}

export interface LolLivePlayer {
  readonly riotId: string;
  readonly icon: string;
  readonly team: number;
  readonly own: boolean;
  readonly champion: string;
  readonly championPicture: string;
  readonly rank: LolRank | null;
  readonly winShare: number | null;
}

export interface LolLiveGame {
  readonly riotId: string;
  readonly queue: LolQueue;
  readonly startedAt: string;
  readonly players: readonly LolLivePlayer[];
  readonly build: LolBuildAdvice | null;
}
