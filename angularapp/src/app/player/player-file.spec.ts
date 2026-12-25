import { Player } from '../../models/player.model';
import { parsePlayers, readPlayerFile } from './player-file';

const HEADER = 'Name,Category,Age,Base price (lakh),Overseas\n';
const VIRAT = { name: 'Virat' } as Player;

describe('Player files', () => {
  it('reads players, however the categories are written', () => {
    const file = parsePlayers(
      `${HEADER}Faf, batsman ,39,200,Yes\r\n\r\n"Russell, Andre",ALL ROUNDER,35,"1,050.5",\r\n`,
      [],
    );
    expect(file.problems).toEqual([]);
    expect(file.players).toEqual([
      { name: 'Faf', category: 'Batsman', age: 39, biddingPrice: 20_000_000, overseas: true },
      {
        name: 'Russell, Andre',
        category: 'All-Rounder',
        age: 35,
        biddingPrice: 105_050_000,
        overseas: false,
      },
    ]);
  });

  it('reads files with semicolons and columns in another order', () => {
    const file = parsePlayers('Age;Base Price (Lakh);NAME;category\n30;30,5;Siraj;Bowler', []);
    expect(file.players).toEqual([
      { name: 'Siraj', category: 'Bowler', age: 30, biddingPrice: 3_050_000, overseas: false },
    ]);
  });

  it('leaves out players who are there already, or twice in the file', () => {
    const file = parsePlayers(
      `${HEADER}VIRAT,Batsman,36,200,No\nFaf,Batsman,39,200,Yes\nfaf,Batsman,39,200,Yes`,
      [VIRAT],
    );
    expect(file.skipped).toEqual(['VIRAT', 'faf']);
    expect(file.players.map((player) => player.name)).toEqual(['Faf']);
  });

  it.each([
    [',Bowler,30,50,No', 'Row 2: the name is missing.'],
    ['Siraj,Batter,30,50,No', 'Row 2: the category of Siraj must be one of Batsman,'],
    ['Siraj,Bowler,30.5,50,No', 'Row 2: the age of Siraj must be 10 to 70.'],
    ['Siraj,Bowler,,50,No', 'Row 2: the age of Siraj must be 10 to 70.'],
    ['Siraj,Bowler,30,free,No', 'Row 2: the base price of Siraj must be a number'],
    ['Siraj,Bowler,30,,No', 'Row 2: the base price of Siraj must be a number'],
    ['Siraj,Bowler,30,50,maybe', 'Row 2: Overseas must be Yes or No for Siraj.'],
    ['', 'There are no players in this file.'],
  ])('explains what is wrong with "%s"', (row, problem) => {
    const file = parsePlayers(HEADER + row, []);
    expect(file.problems).toHaveLength(1);
    expect(file.problems[0]).toContain(problem);
  });

  it('explains when it is not the right kind of file', () => {
    expect(parsePlayers('PK\u0003\u0004', []).problems[0]).toContain('Excel workbook');
    expect(parsePlayers('Virat,Batsman,36,200,No', []).problems[0]).toContain('The first row');
    // A price in rupees must not be taken as lakh.
    expect(parsePlayers('Name,Category,Age,Base price\n', []).problems[0]).toContain('(lakh)');
  });

  it.each([
    ['UTF-8', [0xc3, 0xa9]],
    ["Excel's older encoding", [0xe9]],
  ])('keeps accents in %s', async (_, accent) => {
    const encode = (text: string) => [...new TextEncoder().encode(text)];
    const bytes = [...encode(`${HEADER}Andr`), ...accent, ...encode(',Bowler,30,50,Yes')];
    const file = { arrayBuffer: async () => new Uint8Array(bytes).buffer } as File;
    expect((await readPlayerFile(file, [])).players[0].name).toBe('André');
  });
});
