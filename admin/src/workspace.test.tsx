// @vitest-environment jsdom
import React from 'react';
import {afterEach,beforeEach,describe,expect,it} from 'vitest';
import {cleanup,render,screen,within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {App} from './main';

beforeEach(()=>localStorage.clear());
afterEach(cleanup);
describe('interactive demo',()=>{
 it('creates a product, adjusts stock, and records the movement',async()=>{
  const user=userEvent.setup();render(<App/>);
  await user.click(screen.getByRole('button',{name:'Explore interactive demo'}));
  await screen.findByRole('heading',{name:'Overview'});
  await user.click(screen.getByRole('button',{name:'Products'}));
  await user.click(await screen.findByRole('button',{name:'Add product'}));
  const dialog=screen.getByRole('dialog');
  await user.type(within(dialog).getByLabelText('Product name'),'Test product');
  await user.type(within(dialog).getByLabelText('SKU'),'TEST-001');
  await user.type(within(dialog).getByLabelText('Category'),'Test');
  await user.click(within(dialog).getByRole('button',{name:'Save product'}));
  const name=await screen.findByText('Test product',{exact:true});
  const row=name.closest('tr')!;
  await user.click(within(row).getByRole('button',{name:'Adjust'}));
  const adjust=screen.getByRole('dialog');
  const qty=within(adjust).getByLabelText('Quantity');
  await user.clear(qty);await user.type(qty,'9');
  await user.type(within(adjust).getByLabelText('Reason'),'Test delivery');
  await user.click(within(adjust).getByRole('button',{name:'Record adjustment'}));
  await screen.findByText('Stock updated');
  expect(within(row).getByText('9',{exact:true})).toBeTruthy();
  await user.click(screen.getByRole('button',{name:'Stock movements'}));
  expect(await screen.findByText('Test delivery',{exact:true})).toBeTruthy();
 });
 it('creates a sample team member',async()=>{
  const user=userEvent.setup();render(<App/>);
  await user.click(screen.getByRole('button',{name:'Explore interactive demo'}));
  await user.click(await screen.findByRole('button',{name:'Team'}));
  await user.click(await screen.findByRole('button',{name:'Create account'}));
  const dialog=screen.getByRole('dialog');
  await user.type(within(dialog).getByLabelText('Name',{exact:true}),'Demo staff');
  await user.type(within(dialog).getByLabelText('Email',{exact:true}),'staff-new@example.test');
  await user.type(within(dialog).getByLabelText('Temporary password (12+ characters)'),'TestSecret12345!');
  await user.click(within(dialog).getByRole('button',{name:'Create account'}));
  expect(await screen.findByText('staff-new@example.test')).toBeTruthy();
 });
});
