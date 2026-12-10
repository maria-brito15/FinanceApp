import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import TransactionDialog from './TransactionDialog';
import { transactionApi } from '../services/finance';

jest.mock('../services/finance', () => ({
  transactionApi: { create: jest.fn(), update: jest.fn() },
}));

const categories = [
  { id: 1, name: 'Salário', type: 'income' },
  { id: 8, name: 'Alimentação', type: 'expense' },
  { id: 9, name: 'Moradia', type: 'expense' },
];

function setup(props = {}) {
  const onSaved = jest.fn();
  const onClose = jest.fn();
  render(<TransactionDialog open transaction={null} categories={categories}
    onClose={onClose} onSaved={onSaved} {...props} />);
  return { onSaved, onClose };
}

beforeEach(() => jest.clearAllMocks());

test('shows inline errors and does not call the API for an empty form', async () => {
  setup();
  userEvent.click(screen.getByRole('button', { name: 'Adicionar' }));
  expect(await screen.findByText('Informe uma descrição.')).toBeInTheDocument();
  expect(screen.getByText(/valor maior que zero/)).toBeInTheDocument();
  expect(screen.getByText('Selecione uma categoria.')).toBeInTheDocument();
  expect(screen.getByLabelText('Descrição')).toHaveAttribute('aria-invalid', 'true');
  expect(transactionApi.create).not.toHaveBeenCalled();
});

test('category options follow the selected type', () => {
  setup();
  expect(screen.getByRole('option', { name: 'Alimentação' })).toBeInTheDocument();
  expect(screen.queryByRole('option', { name: 'Salário' })).not.toBeInTheDocument();
  userEvent.click(screen.getByLabelText('Entrada'));
  expect(screen.getByRole('option', { name: 'Salário' })).toBeInTheDocument();
  expect(screen.queryByRole('option', { name: 'Alimentação' })).not.toBeInTheDocument();
});

test('submits a parsed payload (comma decimal) and reports the saved transaction', async () => {
  transactionApi.create.mockResolvedValue({ id: 5 });
  const { onSaved } = setup();
  userEvent.type(screen.getByLabelText('Descrição'), '  Mercado ');
  userEvent.type(screen.getByLabelText('Valor'), '12,50');
  userEvent.selectOptions(screen.getByLabelText('Categoria'), '8');
  userEvent.click(screen.getByRole('button', { name: 'Adicionar' }));

  await waitFor(() => expect(onSaved).toHaveBeenCalledWith({ id: 5 }, false));
  const payload = transactionApi.create.mock.calls[0][0];
  expect(payload).toMatchObject({ categoryId: 8, title: 'Mercado', amount: 12.5 });
  expect(payload.dateTime).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}$/);
});

test('displays field errors returned by the server', async () => {
  transactionApi.create.mockRejectedValue({
    response: { status: 400, data: { error: 'x', fieldErrors: { title: 'Descrição muito longa.' } } },
  });
  setup();
  userEvent.type(screen.getByLabelText('Descrição'), 'a');
  userEvent.type(screen.getByLabelText('Valor'), '1');
  userEvent.selectOptions(screen.getByLabelText('Categoria'), '8');
  userEvent.click(screen.getByRole('button', { name: 'Adicionar' }));
  expect(await screen.findByText('Descrição muito longa.')).toBeInTheDocument();
});

test('editing keeps the original timestamp when the date is untouched', async () => {
  transactionApi.update.mockResolvedValue({ id: 3 });
  const tx = { id: 3, title: 'Aluguel', amount: 1500, dateTime: '2026-12-08T00:00:00', categoryId: 9, type: 'expense' };
  const { onSaved } = setup({ transaction: tx });
  expect(screen.getByLabelText('Descrição')).toHaveValue('Aluguel');
  userEvent.clear(screen.getByLabelText('Valor'));
  userEvent.type(screen.getByLabelText('Valor'), '1600');
  userEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }));
  await waitFor(() => expect(onSaved).toHaveBeenCalledWith({ id: 3 }, true));
  expect(transactionApi.update).toHaveBeenCalledWith(3, expect.objectContaining({
    amount: 1600, dateTime: '2026-12-08T00:00:00',
  }));
});
