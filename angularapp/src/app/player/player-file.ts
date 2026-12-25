import { CATEGORIES, Player, PlayerDetails } from '../../models/player.model';
import { LAKH } from '../shared/money';

const MAX_PLAYERS = 1000;
const MAX_PRICE = 999_999_999_999;

/** What was found in a CSV file. With any problems, nothing should be imported. */
export interface PlayerFile {
  players: PlayerDetails[];
  /** Left out, because there already is a player with that name. */
  skipped: string[];
  problems: string[];
}

export async function readPlayerFile(file: File, existing: Player[]): Promise<PlayerFile> {
  return parsePlayers(decode(await file.arrayBuffer()), existing);
}

/** Excel saves CSV files in an older encoding unless told otherwise, which would garble names such as André. */
function decode(bytes: ArrayBuffer): string {
  try {
    return new TextDecoder('utf-8', { fatal: true }).decode(bytes);
  } catch {
    return new TextDecoder('windows-1252').decode(bytes);
  }
}

export function parsePlayers(text: string, existing: Player[]): PlayerFile {
  const file: PlayerFile = { players: [], skipped: [], problems: [] };
  if (text.startsWith('PK')) {
    file.problems.push(
      'This is an Excel workbook. Save it as CSV first (File, Save As), then choose that file.',
    );
    return file;
  }

  // Excel uses semicolons in countries that write 30,5 instead of 30.5.
  const separator = /^[^\n,]*;/.test(text) ? ';' : ',';
  const [header, ...rows] = splitCsv(text, separator);
  const titles = header.map(simplify);
  const column = {
    name: titles.indexOf('name'),
    category: titles.indexOf('category'),
    age: titles.indexOf('age'),
    lakh: titles.indexOf('basepricelakh'),
    overseas: titles.indexOf('overseas'),
  };
  if ([column.name, column.category, column.age, column.lakh].includes(-1)) {
    file.problems.push(
      'The first row must have the column names Name, Category, Age and Base price (lakh). Overseas is optional.',
    );
    return file;
  }

  const names = new Set(existing.map((player) => player.name.trim().toLowerCase()));
  rows.forEach((cells, index) => {
    const cell = (position: number) => (cells[position] ?? '').trim();
    if (cells.every((value) => !value.trim())) {
      return;
    }
    // Counted as Excel does: the column names are row 1.
    const problem = (what: string) => file.problems.push(`Row ${index + 2}: ${what}`);

    const name = cell(column.name);
    if (!name || name.length > 100) {
      problem(name ? 'the name is longer than 100 characters.' : 'the name is missing.');
      return;
    }
    if (names.has(name.toLowerCase())) {
      file.skipped.push(name);
      return;
    }
    names.add(name.toLowerCase());

    const category = CATEGORIES.find(
      (option) => simplify(option) === simplify(cell(column.category)),
    );
    const age = Number(cell(column.age) || NaN);
    const biddingPrice = Math.round(toNumber(cell(column.lakh), separator) * LAKH);
    const overseas = toYesOrNo(cell(column.overseas));
    if (!category) {
      problem(`the category of ${name} must be one of ${CATEGORIES.join(', ')}.`);
    } else if (!Number.isInteger(age) || age < 10 || age > 70) {
      problem(`the age of ${name} must be 10 to 70.`);
    } else if (!(biddingPrice > 0 && biddingPrice <= MAX_PRICE)) {
      problem(`the base price of ${name} must be a number, in lakh.`);
    } else if (overseas === null) {
      problem(`Overseas must be Yes or No for ${name}.`);
    } else {
      file.players.push({ name, category, age, biddingPrice, overseas });
    }
  });

  if (file.players.length > MAX_PLAYERS) {
    file.problems.push(
      `A file can have at most ${MAX_PLAYERS} players. Split it into smaller files.`,
    );
  } else if (!file.players.length && !file.skipped.length && !file.problems.length) {
    file.problems.push('There are no players in this file.');
  }
  return file;
}

/** So that "All rounder" and "ALL-ROUNDER" are the same. */
function simplify(text: string): string {
  return text.toLowerCase().replace(/[^a-z]/g, '');
}

function toNumber(text: string, separator: string): number {
  const plain = separator === ';' ? text.replace(',', '.') : text.replaceAll(',', '');
  return Number(plain || NaN);
}

function toYesOrNo(text: string): boolean | null {
  if (/^(yes|y|true|1)$/i.test(text)) {
    return true;
  }
  return /^(no|n|false|0|)$/i.test(text) ? false : null;
}

/** Cells may be "quoted", and then contain separators, line breaks and doubled quotes. */
function splitCsv(text: string, separator: string): string[][] {
  const rows = [['']];
  let quoted = false;
  for (let i = 0; i < text.length; i++) {
    const character = text[i];
    const row = rows[rows.length - 1];
    const last = row.length - 1;
    if (quoted) {
      if (character !== '"') {
        row[last] += character;
      } else if (text[i + 1] === '"') {
        row[last] += '"';
        i++;
      } else {
        quoted = false;
      }
    } else if (character === '"' && !row[last]) {
      quoted = true;
    } else if (character === separator) {
      row.push('');
    } else if (character === '\n') {
      rows.push(['']);
    } else if (character !== '\r') {
      row[last] += character;
    }
  }
  return rows;
}
